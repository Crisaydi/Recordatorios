package com.example.recordatorios

import androidx.room.withTransaction
import com.example.recordatorios.datos.*
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response

data class EstadoSincronizacion(val trabajando: Boolean = false,
    val mensaje: String = "Los datos locales están disponibles.")
interface RepositorioRecordatorios {
    val preferencias: Flow<Preferencias>
    val avisoPreferencias: StateFlow<String?>
    val sincronizacion: StateFlow<EstadoSincronizacion>
    val conectada: StateFlow<Boolean>
    fun observarTodos(): Flow<List<Recordatorio>>
    fun observarPorId(id: Int): Flow<Recordatorio?>
    suspend fun guardar(titulo: String, descripcion: String?, categoria: Categoria,
        prioridad: Prioridad, id: Int? = null)
    suspend fun cambiarEstado(id: Int)
    suspend fun eliminar(id: Int)
    suspend fun cambiarTema(tema: Tema)
    suspend fun cambiarOrden(orden: Orden)
    suspend fun cambiarCompletados(mostrar: Boolean)
    suspend fun probarDatoInvalido()
    fun solicitarSincronizacion()
    fun escenario(valor: EscenarioRed)
}
class RepositorioLocalFirst(
    private val db: BaseRecordatorios,
    private val configuracion: PreferenciasRepositorio,
    private val servicio: ServicioRecordatorios,
    private val red: Conectividad,
    private val control: ControlServicio,
    private val scope: CoroutineScope
) : RepositorioRecordatorios {
    private val dao = db.recordatorios()
    private val mutex = Mutex()
    private val solicitudes = Channel<Unit>(Channel.CONFLATED)
    private val _sincronizacion = MutableStateFlow(EstadoSincronizacion())
    override val sincronizacion = _sincronizacion.asStateFlow()
    override val preferencias = configuracion.flujo
    override val avisoPreferencias = configuracion.aviso
    override val conectada = red.conectada
    init {
        scope.launch { red.conectada.collect { if (it) solicitarSincronizacion() } }
        scope.launch { for (solicitud in solicitudes) sincronizar() }
    }
    override fun observarTodos() = dao.observarTodos().map { filas -> filas.map { it.aDominio() } }
    override fun observarPorId(id: Int) = dao.observarPorId(id).map { it?.aDominio() }
    override suspend fun guardar(titulo: String, descripcion: String?, categoria: Categoria,
        prioridad: Prioridad, id: Int?) {
        require(titulo.trim().length >= 4 && (descripcion?.length ?: 0) <= 200)
        require(categoria in categoriasDisponibles && prioridad in prioridadesDisponibles)
        db.withTransaction {
            if (id == null) dao.insertar(RecordatorioEntidad(clave = UUID.randomUUID().toString(),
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
        db.withTransaction {
            val actual = requireNotNull(dao.porId(id)); require(!actual.eliminado)
            dao.actualizar(actual.copy(completado = !actual.completado, revision = actual.revision + 1,
                pendiente = true, errorSincronizacion = null))
        }; solicitarSincronizacion()
    }
    override suspend fun eliminar(id: Int) { dao.eliminar(id); solicitarSincronizacion() }
    override suspend fun cambiarTema(tema: Tema) = configuracion.cambiarTema(tema)
    override suspend fun cambiarOrden(orden: Orden) = configuracion.cambiarOrden(orden)
    override suspend fun cambiarCompletados(mostrar: Boolean) = configuracion.cambiarCompletados(mostrar)
    override suspend fun probarDatoInvalido() = configuracion.probarDatoInvalido()
    override fun solicitarSincronizacion() { solicitudes.trySend(Unit) }
    override fun escenario(valor: EscenarioRed) { control.escenario.set(valor) }
    private fun <T> Response<T>.verificar(): Response<T> {
        if (!isSuccessful) throw FalloHttp(code())
        return this
    }
    // Una sola sincronización; las modificaciones locales siguen siendo posibles.
    // Una confirmación de revisión antigua nunca confirma una edición más reciente.
    private suspend fun sincronizar() = mutex.withLock {
        if (!red.conectada.value) {
            _sincronizacion.value = EstadoSincronizacion(mensaje =
                "Sin conexión. Los cambios están guardados y quedan pendientes.")
            return@withLock
        }
        _sincronizacion.value = EstadoSincronizacion(true, "Sincronizando…")
        try {
            for (fila in dao.pendientes()) {
                try {
                    if (fila.eliminado) {
                        val respuesta = servicio.eliminar(fila.clave)
                        if (respuesta.code() != 404) respuesta.verificar()
                    } else {
                        val respuesta = servicio.guardar(fila.clave, fila.aDto()).verificar()
                        val confirmado = respuesta.body()
                        require(confirmado != null && confirmado.valido() &&
                            confirmado.clave == fila.clave && confirmado.revision == fila.revision) {
                            "El servicio devolvió datos inválidos."
                        }
                    }
                    dao.confirmar(fila.clave, fila.revision)
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    dao.marcarError(fila.clave, fila.revision, mensaje(e)); throw e
                }
            }
            val remotos = requireNotNull(servicio.consultar().verificar().body()) {
                "El servicio devolvió una respuesta vacía."
            }
            require(remotos.all { it.valido() } && remotos.map { it.clave }.distinct().size == remotos.size) {
                "El servicio devolvió datos inválidos."
            }
            db.withTransaction {
                for (dto in remotos) {
                    val local = dao.porClave(dto.clave)
                    if (local == null) dao.insertar(dto.aEntidad())
                    else if (!local.pendiente && !local.eliminado && dto.revision >= local.revision)
                        dao.actualizar(dto.aEntidad(local.id))
                }
            }
            val quedan = dao.pendientes().size
            _sincronizacion.value = EstadoSincronizacion(mensaje = if (quedan == 0)
                "Sincronización completada." else "$quedan cambios pendientes.")
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { _sincronizacion.value = EstadoSincronizacion(mensaje = mensaje(e)) }
    }
    private fun mensaje(e: Exception): String = when (e) {
        is SocketTimeoutException -> "Tiempo de espera agotado. Los datos locales se conservan; podés reintentar."
        is FalloHttp -> if (e.codigo in 400..499)
            "Solicitud rechazada (HTTP ${e.codigo}). Revisá los datos y reintentá."
            else "Error del servidor (HTTP ${e.codigo}). Reintentá más tarde."
        is IOException -> "No se pudo conectar con el servicio. Los cambios siguen guardados localmente."
        else -> "No se pudo completar la operación. Los datos locales se conservan."
    }
    private class FalloHttp(val codigo: Int) : Exception()
}
