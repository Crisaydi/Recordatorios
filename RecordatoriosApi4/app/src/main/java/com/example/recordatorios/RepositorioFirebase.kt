package com.example.recordatorios

import androidx.room.withTransaction
import com.example.recordatorios.datos.*
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import java.util.UUID

class RepositorioFirebase(private val db: BaseRecordatorios,
    private val configuracion: PreferenciasRepositorio, private val fuente: FuenteFirestore,
    private val auth: FirebaseAuth, val uid: String, private val red: Conectividad,
    private val sesionInvalida: () -> Unit) : RepositorioRecordatorios {
    private val trabajo = SupervisorJob()
    private val scope = CoroutineScope(trabajo + Dispatchers.IO)
    private val solicitudes = Channel<Unit>(Channel.CONFLATED)
    private val dao = db.recordatorios()
    private val _sync = MutableStateFlow(EstadoSincronizacion())
    override val sincronizacion = _sync.asStateFlow()
    override val conectada = red.conectada
    override val preferencias = configuracion.flujo
    override val avisoPreferencias = configuracion.aviso
    @Volatile private var activo = true
    private fun verificar() { check(activo && trabajo.isActive && auth.currentUser?.uid == uid) { "Sesión finalizada" } }
    private val escucha = fuente.observarCambios(::solicitarSincronizacion) { e ->
        if (activo && auth.currentUser?.uid == uid) {
            _sync.value = EstadoSincronizacion(mensaje = mensaje(e))
            if(e.code == FirebaseFirestoreException.Code.UNAUTHENTICATED) sesionInvalida()
        }
    }
    init {
        scope.launch { red.conectada.collect { if(it) solicitarSincronizacion() } }
        scope.launch { for (solicitud in solicitudes) sincronizar() }
    }
    fun cerrar() { activo = false; escucha.remove(); solicitudes.close(); trabajo.cancel() }
    override fun observarTodos() = dao.observarTodos().map { filas -> verificar(); filas.map { it.aDominio() } }
    override fun observarPorId(id: Int) = dao.observarPorId(id).map { verificar(); it?.aDominio() }
    override suspend fun guardar(titulo: String, descripcion: String?, categoria: Categoria, prioridad: Prioridad, id: Int?) {
        verificar()
        require(titulo.trim().length in 4..200 && (descripcion?.length ?: 0) <= 200)
        require(categoria in categoriasDisponibles && prioridad in prioridadesDisponibles)
        db.withTransaction {
            verificar()
            if(id == null) dao.insertar(RecordatorioEntidad(clave = UUID.randomUUID().toString(),
                titulo = titulo.trim(), descripcion = descripcion, categoria = categoria.nombre,
                prioridad = prioridad.etiqueta, fecha = System.currentTimeMillis()))
            else {
                val actual = requireNotNull(dao.porId(id)); require(!actual.eliminado)
                dao.actualizar(actual.copy(titulo = titulo.trim(), descripcion = descripcion,
                    categoria = categoria.nombre, prioridad = prioridad.etiqueta,
                    revision = actual.revision + 1, pendiente = true, errorSincronizacion = null))
            }
        }
        solicitarSincronizacion()
    }
    override suspend fun cambiarEstado(id: Int) {
        verificar(); db.withTransaction {
            verificar(); val actual = requireNotNull(dao.porId(id)); require(!actual.eliminado)
            dao.actualizar(actual.copy(completado = !actual.completado, revision = actual.revision + 1,
                pendiente = true, errorSincronizacion = null))
        }; solicitarSincronizacion()
    }
    override suspend fun eliminar(id: Int) { verificar(); dao.eliminar(id); solicitarSincronizacion() }
    override suspend fun cambiarTema(tema: Tema) { verificar(); configuracion.cambiarTema(tema) }
    override suspend fun cambiarOrden(orden: Orden) { verificar(); configuracion.cambiarOrden(orden) }
    override suspend fun cambiarCompletados(mostrar: Boolean) { verificar(); configuracion.cambiarCompletados(mostrar) }
    override suspend fun probarDatoInvalido() { verificar(); configuracion.probarDatoInvalido() }
    override fun escenario(valor: EscenarioRed) { /* Los escenarios simulados de API 3 no se utilizan. */ }
    override fun solicitarSincronizacion() { if(activo) solicitudes.trySend(Unit) }
    private suspend fun sincronizar() {
        try {
            verificar()
            if(!red.conectada.value) {
                _sync.value = EstadoSincronizacion(mensaje = "Sin conexión. Los cambios quedan guardados y pendientes en este teléfono.")
                return
            }
            _sync.value = EstadoSincronizacion(true, "Sincronizando…")
            auth.currentUser?.getIdToken(false)?.await()
            for(fila in dao.pendientes()) {
                verificar()
                try {
                    withTimeout(20000) { fuente.enviar(fila) }
                    verificar(); dao.confirmar(fila.clave, fila.revision)
                } catch(e: CancellationException) { throw e }
                catch(e: Exception) { verificar(); dao.marcarError(fila.clave, fila.revision, mensaje(e)); throw e }
            }
            val remotos = withTimeout(20000) { fuente.recuperar() }
            verificar()
            db.withTransaction {
                for(dto in remotos) {
                    verificar()
                    val local = dao.porClave(dto.clave)
                    // No pisar una edición realizada mientras se consultaba el servicio.
                    if(local == null) dao.insertar(dto.aEntidad())
                    else if(!local.pendiente) dao.actualizar(dto.aEntidad(local.id))
                }
            }
            verificar()
            val pendientes = dao.pendientes().size
            _sync.value = EstadoSincronizacion(mensaje = if(pendientes == 0) "Sincronización completada."
                else "$pendientes cambios pendientes de sincronización.")
        } catch(e: TimeoutCancellationException) {
            if(activo) _sync.value = EstadoSincronizacion(mensaje = "Se agotó el tiempo de espera. Los datos locales se conservan; podés reintentar.")
        } catch(e: CancellationException) { throw e }
        catch(e: Exception) {
            if(activo && auth.currentUser?.uid == uid) {
                _sync.value = EstadoSincronizacion(mensaje = mensaje(e))
                if(e is FirebaseAuthInvalidUserException || (e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.UNAUTHENTICATED)) sesionInvalida()
            }
        }
    }
    suspend fun probarAcceso(otroUid: String): String {
        verificar()
        val rechazado = withTimeout(20000) { fuente.comprobarAccesoAjeno(otroUid.trim()) }
        verificar()
        return if(rechazado) "Acceso ajeno rechazado por el servicio. Los datos de la otra cuenta no se incorporaron al teléfono."
            else "La lectura fue permitida. Revisá las reglas publicadas antes de distribuir la aplicación."
    }
    private fun mensaje(e: Exception): String = when(e) {
        is FirebaseFirestoreException -> when(e.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "El servicio rechazó la operación. Verificá los permisos de la cuenta. Los datos locales se conservan."
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "La sesión dejó de ser válida. Iniciá sesión nuevamente."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "El servicio no está disponible. Los cambios locales siguen pendientes."
            else -> "No se pudo sincronizar. Los datos locales se conservan; podés reintentar."
        }
        is FirebaseNetworkException -> "No se pudo conectar. Los cambios locales siguen pendientes."
        else -> "No se pudo sincronizar. Los datos locales se conservan; podés reintentar."
    }
}
