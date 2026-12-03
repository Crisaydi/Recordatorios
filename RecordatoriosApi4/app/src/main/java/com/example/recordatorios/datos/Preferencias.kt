package com.example.recordatorios.datos

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.*

private val Context.preferenciasDataStore by preferencesDataStore("preferencias_api3")
enum class Tema { SISTEMA, CLARO, OSCURO }
enum class Orden { FECHA, TITULO, PRIORIDAD }
data class Preferencias(val tema: Tema = Tema.SISTEMA, val orden: Orden = Orden.FECHA,
    val mostrarCompletados: Boolean = true)
class PreferenciasRepositorio(context: Context) {
    private val store = context.applicationContext.preferenciasDataStore
    private val tema = stringPreferencesKey("tema")
    private val orden = stringPreferencesKey("orden")
    private val completados = booleanPreferencesKey("mostrar_completados")
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso = _aviso.asStateFlow()
    val flujo: Flow<Preferencias> = store.data.catch { e ->
        if (e is IOException) {
            _aviso.value = "No se pudieron leer las preferencias. Se aplican los valores predeterminados."
            emit(emptyPreferences())
        } else throw e
    }.map { p ->
        val t = Tema.entries.find { it.name == p[tema] }
        val o = Orden.entries.find { it.name == p[orden] }
        if ((p[tema] != null && t == null) || (p[orden] != null && o == null)) {
            _aviso.value = "Se encontró una opción desconocida. Se aplicó el valor predeterminado."
        }
        Preferencias(t ?: Tema.SISTEMA, o ?: Orden.FECHA, p[completados] ?: true)
    }
    suspend fun cambiarTema(valor: Tema) { store.edit { it[tema] = valor.name }; _aviso.value = null }
    suspend fun cambiarOrden(valor: Orden) { store.edit { it[orden] = valor.name }; _aviso.value = null }
    suspend fun cambiarCompletados(valor: Boolean) { store.edit { it[completados] = valor }; _aviso.value = null }
    suspend fun probarDatoInvalido() { store.edit { it[orden] = "OPCION_DESCONOCIDA" } }
}
