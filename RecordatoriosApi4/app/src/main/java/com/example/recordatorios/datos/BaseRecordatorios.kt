package com.example.recordatorios.datos

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recordatorios", indices = [Index(value = ["clave"], unique = true)])
data class RecordatorioEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clave: String,
    val titulo: String,
    val descripcion: String?,
    val categoria: String,
    val prioridad: String,
    val completado: Boolean = false,
    val fecha: Long,
    val revision: Long = 1,
    val pendiente: Boolean = true,
    val eliminado: Boolean = false,
    val errorSincronizacion: String? = null
)
@Dao
interface RecordatorioDao {
    @Query("SELECT * FROM recordatorios WHERE eliminado = 0 ORDER BY fecha DESC")
    fun observarTodos(): Flow<List<RecordatorioEntidad>>
    @Query("SELECT * FROM recordatorios WHERE id = :id AND eliminado = 0")
    fun observarPorId(id: Int): Flow<RecordatorioEntidad?>
    @Query("SELECT * FROM recordatorios WHERE completado = :completado AND eliminado = 0")
    fun observarPorEstado(completado: Boolean): Flow<List<RecordatorioEntidad>>
    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun porId(id: Int): RecordatorioEntidad?
    @Query("SELECT * FROM recordatorios WHERE clave = :clave")
    suspend fun porClave(clave: String): RecordatorioEntidad?
    @Query("SELECT * FROM recordatorios WHERE pendiente = 1")
    suspend fun pendientes(): List<RecordatorioEntidad>
    @Insert suspend fun insertar(entidad: RecordatorioEntidad): Long
    @Update suspend fun actualizar(entidad: RecordatorioEntidad)
    // Borrado lógico: se conserva la operación pendiente hasta confirmarla en el servicio.
    @Query("UPDATE recordatorios SET eliminado = 1, pendiente = 1, revision = revision + 1, errorSincronizacion = NULL WHERE id = :id")
    suspend fun eliminar(id: Int)
    @Query("UPDATE recordatorios SET pendiente = 0, errorSincronizacion = NULL WHERE clave = :clave AND revision = :revision")
    suspend fun confirmar(clave: String, revision: Long)
    @Query("UPDATE recordatorios SET errorSincronizacion = :mensaje WHERE clave = :clave AND revision = :revision")
    suspend fun marcarError(clave: String, revision: Long, mensaje: String)
}
@Database(entities = [RecordatorioEntidad::class], version = 1, exportSchema = true)
abstract class BaseRecordatorios : RoomDatabase() {
    abstract fun recordatorios(): RecordatorioDao
    companion object {
        private val cuentas = mutableMapOf<String, BaseRecordatorios>()
        @Synchronized fun paraCuenta(context: Context, uid: String): BaseRecordatorios {
            require(uid.isNotBlank())
            val nombre = nombreBaseCuenta(uid)
            return cuentas.getOrPut(nombre) { Room.databaseBuilder(context.applicationContext,
                BaseRecordatorios::class.java, nombre).build() }
        }

        @Volatile private var instancia: BaseRecordatorios? = null
        fun obtener(context: Context): BaseRecordatorios = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext,
                BaseRecordatorios::class.java, "recordatorios_api3.db").build().also { instancia = it }
        }
    }
}
