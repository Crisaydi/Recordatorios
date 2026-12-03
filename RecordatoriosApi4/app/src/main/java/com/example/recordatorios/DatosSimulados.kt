package com.example.recordatorios

val recordatoriosSimulados: List<Recordatorio> = listOf(
    Recordatorio(
        id = 1,
        titulo = "Entregar trabajo práctico",
        categoria = Categoria("Estudio"),
        prioridad = Prioridad.Alta,
        descripcion = "Completar la actividad de Programación Mobile."
    ),
    Recordatorio(
        id = 2,
        titulo = "Comprar alimentos",
        categoria = Categoria("Personal"),
        prioridad = Prioridad.Media,
        estado = EstadoRecordatorio.Completado
    ),
    Recordatorio(
        id = 3,
        titulo = "Revisar correo",
        categoria = Categoria("Trabajo"),
        prioridad = Prioridad.Baja
    ),
    Recordatorio(
        id = 4,
        titulo = "Repasar Kotlin",
        categoria = Categoria("Estudio"),
        prioridad = Prioridad.Alta
    )
)
val categoriasSinRepetir: Set<Categoria> =
    recordatoriosSimulados.map { it.categoria }.toSet()

val etiquetasPorCategoria: Map<Categoria, String> = mapOf(
    Categoria("Estudio") to "Estudio",
    Categoria("Personal") to "Personal",
    Categoria("Trabajo") to "Trabajo"
)

val recordatoriosPendientes: List<Recordatorio> =
    recordatoriosSimulados.filter {
        it.estado == EstadoRecordatorio.Pendiente
    }

val recordatoriosPrioridadAlta: List<Recordatorio> =
    recordatoriosSimulados.filter {
        it.prioridad == Prioridad.Alta
    }