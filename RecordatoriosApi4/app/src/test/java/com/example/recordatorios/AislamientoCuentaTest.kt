package com.example.recordatorios
import com.example.recordatorios.datos.*
import org.junit.Assert.*
import org.junit.Test
class AislamientoCuentaTest {
    @Test fun cadaCuentaTieneUnArchivoDiferente() {
        assertNotEquals(nombreBaseCuenta("usuarioA"), nombreBaseCuenta("usuarioB"))
        assertEquals(nombreBaseCuenta("usuarioA"), nombreBaseCuenta("usuarioA"))
        assertFalse(nombreBaseCuenta("usuarioA").contains("usuarioA"))
    }
    @Test fun uidNoSeInterpretaComoRuta() {
        val archivo = nombreBaseCuenta("../usuario/con/ruta")
        assertFalse(archivo.contains('/'))
        assertFalse(archivo.contains(".."))
    }
    @Test fun mapeoRemotoConservaClaveYBorrado() {
        val remoto = DocumentoCloud("clave-estable", "Estudiar", null, "Estudio", "Alta", false,
            12345L, 7L, true)
        val local = remoto.aEntidad(9)
        assertEquals("clave-estable", local.clave)
        assertEquals(9, local.id)
        assertTrue(local.eliminado)
        assertFalse(local.pendiente)
    }
}
