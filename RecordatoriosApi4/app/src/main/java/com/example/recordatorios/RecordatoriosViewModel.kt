package com.example.recordatorios
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recordatorios.datos.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class RecordatoriosViewModel(private val repositorio: RepositorioRecordatorios) : ViewModel() {
    val preferencias = repositorio.preferencias.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5000), Preferencias())
    val avisoPreferencias = repositorio.avisoPreferencias
    val sincronizacion = repositorio.sincronizacion
    val conectada = repositorio.conectada
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje = _mensaje.asStateFlow()
    val listado: StateFlow<ListadoUiState> = combine(repositorio.observarTodos(), preferencias) { todos, p ->
        val visibles = todos.filter { p.mostrarCompletados || it.estado != EstadoRecordatorio.Completado }
        val ordenados = when (p.orden) {
            Orden.FECHA -> visibles.sortedByDescending { it.fecha }
            Orden.TITULO -> visibles.sortedBy { it.titulo.lowercase() }
            Orden.PRIORIDAD -> visibles.sortedBy {
                when(it.prioridad) { Prioridad.Alta -> 0; Prioridad.Media -> 1; else -> 2 }
            }
        }
        if (ordenados.isEmpty()) ListadoUiState.Vacio else ListadoUiState.ConDatos(ordenados)
    }.catch { emit(ListadoUiState.Error("No se pudo leer la base local. Intentá abrir nuevamente la aplicación.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListadoUiState.Cargando)
    private val _formulario = MutableStateFlow(FormularioUiState())
    val formulario = _formulario.asStateFlow()
    private val _detalle = MutableStateFlow<DetalleUiState>(DetalleUiState.Cargando)
    val detalle = _detalle.asStateFlow()
    private var cargaDetalle: Job? = null
    fun iniciarCreacion() { _formulario.value = FormularioUiState() }
    fun iniciarEdicion(registro: Recordatorio) {
        _formulario.value = FormularioUiState(idEdicion = registro.id, titulo = registro.titulo,
            descripcion = registro.descripcion.orEmpty(), categoria = registro.categoria,
            prioridad = registro.prioridad)
    }
    private fun modificar(cambio: (FormularioUiState) -> FormularioUiState) {
        _formulario.update { if(it.enviando || it.guardadoExitoso) it
            else validar(cambio(it).copy(errorGuardado = null)) }
    }
    fun cambiarTitulo(valor: String) = modificar { it.copy(titulo = valor) }
    fun cambiarDescripcion(valor: String) = modificar { it.copy(descripcion = valor) }
    fun cambiarCategoria(valor: Categoria) = modificar { it.copy(categoria = valor) }
    fun cambiarPrioridad(valor: Prioridad) = modificar { it.copy(prioridad = valor) }
    private fun validar(e: FormularioUiState) = e.copy(
        errorTitulo = if(e.titulo.trim().length < 4) "Ingresá al menos 4 caracteres."
            else if(e.titulo.trim().length > 200) "El título no puede superar los 200 caracteres." else null,
        errorDescripcion = if(e.descripcion.length > 200) "La descripción no puede superar los 200 caracteres." else null,
        errorCategoria = if(e.categoria !in categoriasDisponibles) "Seleccioná una categoría válida." else null,
        errorPrioridad = if(e.prioridad !in prioridadesDisponibles) "Seleccioná una prioridad." else null)
    fun guardar() {
        val e = validar(_formulario.value); _formulario.value = e
        if(!e.puedeGuardar) return
        _formulario.update { it.copy(enviando = true) }
        viewModelScope.launch {
            try {
                repositorio.guardar(e.titulo, e.descripcion.trim().ifEmpty { null },
                    requireNotNull(e.categoria), requireNotNull(e.prioridad), e.idEdicion)
                _formulario.update { it.copy(enviando = false, guardadoExitoso = true) }
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) {
                _formulario.update { it.copy(enviando = false,
                    errorGuardado = "No se pudo guardar en la base local. Podés volver a intentarlo.") }
            }
        }
    }
    fun cargarDetalle(id: Int) {
        cargaDetalle?.cancel()
        cargaDetalle = viewModelScope.launch {
            repositorio.observarPorId(id).catch {
                _detalle.value = DetalleUiState.Error("No se pudo leer el recordatorio.")
            }.collect { registro -> _detalle.value = if(registro == null)
                DetalleUiState.Error("El recordatorio ya no está disponible.") else DetalleUiState.ConDatos(registro) }
        }
    }
    private fun operacion(accion: suspend () -> Unit) {
        viewModelScope.launch {
            try { accion(); _mensaje.value = null }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) { _mensaje.value = "No se pudo guardar el cambio. Intentá nuevamente." }
        }
    }
    fun eliminar(id: Int, alEliminar: () -> Unit) = operacion { repositorio.eliminar(id); alEliminar() }
    fun cambiarEstado(id: Int) = operacion { repositorio.cambiarEstado(id) }
    fun tema(valor: Tema) = operacion { repositorio.cambiarTema(valor) }
    fun orden(valor: Orden) = operacion { repositorio.cambiarOrden(valor) }
    fun completados(valor: Boolean) = operacion { repositorio.cambiarCompletados(valor) }
    fun datoInvalido() = operacion { repositorio.probarDatoInvalido() }
    fun sincronizar() = repositorio.solicitarSincronizacion()
    fun escenario(valor: EscenarioRed) = repositorio.escenario(valor)
}
