package com.example.recordatorios

data class Categoria(
    val nombre: String
) {
    init {
        require(nombre.isNotBlank()) {
            "La categoría debe tener un nombre."
        }
    }
}
sealed class Prioridad(val etiqueta: String) {
    object Alta : Prioridad("Alta")
    object Media : Prioridad("Media")
    object Baja : Prioridad("Baja")
}

sealed class EstadoRecordatorio(val etiqueta: String) {
    object Pendiente : EstadoRecordatorio("Pendiente")
    object Completado : EstadoRecordatorio("Completado")
}
data class Recordatorio(
    val id: Int,
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio = EstadoRecordatorio.Pendiente,
    val descripcion: String? = null
) {
    init {
        require(id > 0) {
            "El identificador debe ser mayor que cero."
        }
        require(titulo.isNotBlank()) {
            "El título no puede estar vacío."
        }
    }
}