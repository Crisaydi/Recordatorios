package com.example.recordatorios

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun recordatorioValidoTieneValoresPredeterminados() {
        val recordatorio = Recordatorio(
            id = 1,
            titulo = "Estudiar Kotlin",
            categoria = Categoria("Estudio"),
            prioridad = Prioridad.Alta
        )

        assertEquals(
            EstadoRecordatorio.Pendiente,
            recordatorio.estado
        )
        assertNull(recordatorio.descripcion)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaTituloVacio() {
        Recordatorio(
            id = 1,
            titulo = "",
            categoria = Categoria("Estudio"),
            prioridad = Prioridad.Alta
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaIdentificadorCero() {
        Recordatorio(
            id = 0,
            titulo = "Estudiar Kotlin",
            categoria = Categoria("Estudio"),
            prioridad = Prioridad.Alta
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaCategoriaConSoloEspacios() {
        Categoria("   ")
    }
}