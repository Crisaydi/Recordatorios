package com.example.recordatorios

import com.example.recordatorios.datos.*
import java.nio.file.Files
import java.net.SocketTimeoutException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SincronizacionTest {
    private fun dto(revision: Long = 1) = RecordatorioDto("clave-estable", "Preparar entrega",
        null, "Estudio", "Alta", false, 1000, revision)
    private fun escenario(prueba: suspend (ServicioRecordatorios, ControlServicio) -> Unit) = runBlocking {
        val archivo = Files.createTempFile("servicio", ".json").toFile()
        archivo.delete()
        val control = ControlServicio()
        val cliente = OkHttpClient.Builder().addInterceptor(ServicioSimulado(archivo, control)).build()
        val api = Retrofit.Builder().baseUrl("http://localhost/").client(cliente)
            .addConverterFactory(GsonConverterFactory.create()).build().create(ServicioRecordatorios::class.java)
        try { prueba(api, control) } finally {
            archivo.delete(); cliente.dispatcher.executorService.shutdown(); cliente.connectionPool.evictAll()
        }
    }
    @Test fun reintentarPutNoDuplica() = escenario { api, _ ->
        api.guardar(dto().clave, dto()); api.guardar(dto().clave, dto())
        assertEquals(1, api.consultar().body()!!.size)
    }
    @Test fun revisionAntiguaNoSobrescribeNueva() = escenario { api, _ ->
        api.guardar(dto().clave, dto(2)); api.guardar(dto().clave, dto(1))
        assertEquals(2L, api.consultar().body()!!.single().revision)
    }
    @Test fun eliminarEsIdempotente() = escenario { api, _ ->
        api.guardar(dto().clave, dto()); api.eliminar(dto().clave); api.eliminar(dto().clave)
        assertTrue(api.consultar().body()!!.isEmpty())
    }
    @Test fun diferenciaErroresHttp() = escenario { api, control ->
        control.escenario.set(EscenarioRed.SOLICITUD); assertEquals(400, api.consultar().code())
        control.escenario.set(EscenarioRed.SERVIDOR); assertEquals(503, api.consultar().code())
    }
    @Test fun timeoutNoBorraDatosDelServicio() = escenario { api, control ->
        api.guardar(dto().clave, dto()); control.escenario.set(EscenarioRed.TIMEOUT)
        try { api.consultar(); fail("Debía producir timeout") } catch(_: SocketTimeoutException) { }
        control.escenario.set(EscenarioRed.NORMAL)
        assertEquals(1, api.consultar().body()!!.size)
    }
    @Test fun rechazaDtoInvalidoAntesDeImportar() {
        assertFalse(dto().copy(titulo = "Aye").valido())
        assertFalse(dto().copy(categoria = "Desconocida").valido())
    }
}
