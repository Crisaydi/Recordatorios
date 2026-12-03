package com.example.recordatorios.datos

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response as RespuestaRetrofit
import retrofit2.http.*
import java.io.File
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicReference

// Contrato del servicio: clave del cliente estable y PUT idempotente.
data class RecordatorioDto(val clave: String, val titulo: String, val descripcion: String?,
    val categoria: String, val prioridad: String, val completado: Boolean, val fecha: Long,
    val revision: Long)
interface ServicioRecordatorios {
    @GET("recordatorios") suspend fun consultar(): RespuestaRetrofit<List<RecordatorioDto>>
    @PUT("recordatorios/{clave}") suspend fun guardar(@Path("clave") clave: String,
        @Body registro: RecordatorioDto): RespuestaRetrofit<RecordatorioDto>
    @DELETE("recordatorios/{clave}") suspend fun eliminar(@Path("clave") clave: String): RespuestaRetrofit<Unit>
}
enum class EscenarioRed { NORMAL, SERVIDOR, SOLICITUD, TIMEOUT }
class ControlServicio {
    val escenario = AtomicReference(EscenarioRed.NORMAL)
}
// Servicio simulado reproducible: intercepta HTTP de OkHttp y conserva su almacén separado.
// No representa un servidor público ni sincronización entre dispositivos.
class ServicioSimulado(private val archivo: File, private val control: ControlServicio) : Interceptor {
    private val gson = Gson()
    override fun intercept(chain: Interceptor.Chain): Response = synchronized(this) {
        when (control.escenario.get()) {
            EscenarioRed.TIMEOUT -> throw SocketTimeoutException("Timeout simulado")
            EscenarioRed.SERVIDOR -> return@synchronized respuesta(chain, 503, "{}")
            EscenarioRed.SOLICITUD -> return@synchronized respuesta(chain, 400, "{}")
            else -> Unit
        }
        val tipo = object : TypeToken<List<RecordatorioDto>>() {}.type
        val registros: MutableList<RecordatorioDto> = if (archivo.exists())
            gson.fromJson<List<RecordatorioDto>>(archivo.readText(), tipo).toMutableList()
            else mutableListOf()
        val request = chain.request()
        val clave = request.url.pathSegments.last()
        when (request.method) {
            "GET" -> respuesta(chain, 200, gson.toJson(registros))
            "PUT" -> {
                val buffer = okio.Buffer(); requireNotNull(request.body).writeTo(buffer)
                val dto = gson.fromJson(buffer.readUtf8(), RecordatorioDto::class.java)
                if (dto.clave != clave || !dto.valido()) return@synchronized respuesta(chain, 400, "{}")
                val anterior = registros.find { it.clave == clave }
                if (anterior == null || dto.revision >= anterior.revision) {
                    registros.removeAll { it.clave == clave }; registros.add(dto)
                    archivo.writeText(gson.toJson(registros))
                }
                respuesta(chain, 200, gson.toJson(dto))
            }
            "DELETE" -> {
                registros.removeAll { it.clave == clave }; archivo.writeText(gson.toJson(registros))
                respuesta(chain, 204, "")
            }
            else -> respuesta(chain, 405, "{}")
        }
    }
    private fun respuesta(chain: Interceptor.Chain, codigo: Int, texto: String) = Response.Builder()
        .request(chain.request()).protocol(Protocol.HTTP_1_1).code(codigo).message("Servicio simulado")
        .body(texto.toResponseBody("application/json".toMediaType())).build()
}
fun RecordatorioDto.valido(): Boolean = clave.isNotBlank() && titulo.trim().length >= 4 &&
    (descripcion?.length ?: 0) <= 200 && categoria in listOf("Estudio", "Personal", "Trabajo") &&
    prioridad in listOf("Alta", "Media", "Baja") && fecha > 0 && revision > 0
