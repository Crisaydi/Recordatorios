package com.example.recordatorios.datos
import com.example.recordatorios.*
fun RecordatorioEntidad.aDominio() = Recordatorio(id, titulo, Categoria(categoria),
    when (prioridad) { "Alta" -> Prioridad.Alta; "Media" -> Prioridad.Media; else -> Prioridad.Baja },
    if (completado) EstadoRecordatorio.Completado else EstadoRecordatorio.Pendiente,
    descripcion, fecha, if (!pendiente) "Sincronizado" else if (errorSincronizacion != null)
        "Reintento pendiente" else "Pendiente de sincronización")
fun RecordatorioEntidad.aDto() = RecordatorioDto(clave, titulo, descripcion, categoria,
    prioridad, completado, fecha, revision)
fun RecordatorioDto.aEntidad(id: Int = 0) = RecordatorioEntidad(id, clave, titulo.trim(),
    descripcion, categoria, prioridad, completado, fecha, revision, pendiente = false)
