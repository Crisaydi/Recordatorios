package com.example.recordatorios

sealed interface ListadoUiState {
    object Cargando : ListadoUiState
    object Vacio : ListadoUiState

    data class ConDatos(
        val recordatorios: List<Recordatorio>
    ) : ListadoUiState

    data class Error(
        val mensaje: String
    ) : ListadoUiState
}

data class FormularioUiState(
    val idEdicion: Int? = null,
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: Categoria? = null,
    val prioridad: Prioridad? = null,
    val errorTitulo: String? = null,
    val errorDescripcion: String? = null,
    val errorCategoria: String? = null,
    val errorPrioridad: String? = null,
    val enviando: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val errorGuardado: String? = null
) {
    val puedeGuardar: Boolean
        get() = titulo.trim().length >= 4 &&
                descripcion.length <= 200 &&
                categoria in categoriasDisponibles &&
                prioridad != null &&
                errorTitulo == null &&
                errorDescripcion == null &&
                errorCategoria == null &&
                errorPrioridad == null &&
                !enviando &&
                !guardadoExitoso
}

sealed interface DetalleUiState {
    object Cargando : DetalleUiState

    data class ConDatos(
        val recordatorio: Recordatorio
    ) : DetalleUiState

    data class Error(
        val mensaje: String
    ) : DetalleUiState
}

val categoriasDisponibles: List<Categoria> = listOf(
    Categoria("Estudio"),
    Categoria("Personal"),
    Categoria("Trabajo")
)

val prioridadesDisponibles: List<Prioridad> = listOf(
    Prioridad.Alta,
    Prioridad.Media,
    Prioridad.Baja
)

