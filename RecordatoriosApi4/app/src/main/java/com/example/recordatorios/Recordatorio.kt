package com.example.recordatorios

data class Categoria(val nombre: String) {
    init { require(nombre.isNotBlank()) }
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
    val descripcion: String? = null,
    val fecha: Long = System.currentTimeMillis(),
    val sincronizacion: String = "Pendiente"
) {
    init { require(id > 0); require(titulo.isNotBlank()) }
}
