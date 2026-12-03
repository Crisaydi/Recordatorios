package com.example.recordatorios

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.recordatorios.datos.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersistenciaRoomTest {
    @Test fun datosPersistenYConfirmacionAntiguaNoPierdeEdicion() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "prueba-${System.nanoTime()}.db"
        fun abrir() = Room.databaseBuilder(context, BaseRecordatorios::class.java, nombre).build()
        var db = abrir()
        try {
            val fila = RecordatorioEntidad(clave = "uuid-prueba", titulo = "Preparar entrega",
                descripcion = null, categoria = "Estudio", prioridad = "Alta", fecha = 1000)
            val id = db.recordatorios().insertar(fila).toInt()
            db.close(); db = abrir()
            val dao = db.recordatorios()
            assertEquals("Preparar entrega", dao.porId(id)!!.titulo)
            dao.actualizar(dao.porId(id)!!.copy(titulo = "Entrega editada", revision = 2))
            dao.confirmar("uuid-prueba", 1)
            assertTrue(dao.porId(id)!!.pendiente)
            dao.confirmar("uuid-prueba", 2)
            assertFalse(dao.porId(id)!!.pendiente)
            dao.eliminar(id)
            assertTrue(dao.observarTodos().first().isEmpty())
            assertTrue(dao.pendientes().single().eliminado)
        } finally { db.close(); context.deleteDatabase(nombre) }
    }
}
