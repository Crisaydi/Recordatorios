package com.example.recordatorios.datos

import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await

// Modelo remoto explícito, distinto de la entidad Room y del modelo de presentación.
data class DocumentoCloud(val clave: String, val titulo: String, val descripcion: String?,
    val categoria: String, val prioridad: String, val completado: Boolean, val fecha: Long,
    val revision: Long, val eliminado: Boolean) {
    fun aEntidad(id: Int = 0) = RecordatorioEntidad(id, clave, titulo, descripcion, categoria,
        prioridad, completado, fecha, revision, pendiente = false, eliminado = eliminado)
}
class FuenteFirestore(private val cloud: FirebaseFirestore, private val uid: String) {
    private val coleccion get() = cloud.collection("users").document(uid).collection("reminders")
    suspend fun enviar(fila: RecordatorioEntidad) {
        // Una clave estable mantiene el mismo documento en cada reintento.
        coleccion.document(fila.clave).set(mapOf(
            "titulo" to fila.titulo, "descripcion" to fila.descripcion,
            "categoria" to fila.categoria, "prioridad" to fila.prioridad,
            "completado" to fila.completado, "fecha" to fila.fecha,
            "revision" to fila.revision, "eliminado" to fila.eliminado,
            "actualizadoEn" to FieldValue.serverTimestamp()
        )).await()
    }
    suspend fun recuperar(): List<DocumentoCloud> = coleccion.get(Source.SERVER).await().documents.map { d ->
        val titulo = requireNotNull(d.getString("titulo"))
        val descripcion = d.getString("descripcion")
        val categoria = requireNotNull(d.getString("categoria"))
        val prioridad = requireNotNull(d.getString("prioridad"))
        val fecha = requireNotNull(d.getLong("fecha"))
        val revision = requireNotNull(d.getLong("revision"))
        require(titulo.trim().length in 4..200 && (descripcion?.length ?: 0) <= 200)
        require(categoria in setOf("Estudio", "Personal", "Trabajo"))
        require(prioridad in setOf("Alta", "Media", "Baja") && fecha > 0 && revision > 0)
        DocumentoCloud(d.id, titulo, descripcion, categoria, prioridad,
            requireNotNull(d.getBoolean("completado")), fecha, revision,
            d.getBoolean("eliminado") ?: false)
    }
    fun observarCambios(cambio: () -> Unit, error: (FirebaseFirestoreException) -> Unit): ListenerRegistration =
        coleccion.addSnapshotListener { snapshot, fallo ->
            if (fallo != null) error(fallo)
            else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) cambio()
        }
    suspend fun comprobarAccesoAjeno(otroUid: String): Boolean {
        require(otroUid.isNotBlank() && otroUid != uid && '/' !in otroUid)
        return try {
            cloud.collection("users").document(otroUid).collection("reminders")
                .limit(1).get(Source.SERVER).await()
            false
        } catch(e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) true else throw e
        }
    }
}
