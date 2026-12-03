package com.example.recordatorios

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.ui.platform.LocalContext
import com.example.recordatorios.datos.SesionUiState
import com.example.recordatorios.ui.theme.RecordatoriosTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AlmacenSesionViewModel : ViewModel() {
    private var identidad: Pair<String?, Long>? = null
    private var almacen = ViewModelStore()
    fun obtener(uid: String?, generacion: Long): ViewModelStore {
        val nueva = uid to generacion
        if(identidad != nueva) { almacen.clear(); almacen = ViewModelStore(); identidad = nueva }
        return almacen
    }
    override fun onCleared() { almacen.clear() }
}
@Composable
fun AplicacionApi4() {
    val cuenta: CuentaViewModel = viewModel()
    val almacenes: AlmacenSesionViewModel = viewModel()
    val sesion by cuenta.sesion.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observador = LifecycleEventObserver { _, evento ->
            if(evento == Lifecycle.Event.ON_RESUME) cuenta.validar()
        }
        lifecycle.addObserver(observador)
        cuenta.validar()
        onDispose { lifecycle.removeObserver(observador) }
    }
    val uid = sesion.uid
    val almacen = almacenes.obtener(uid, sesion.generacion)
    if(uid == null) RecordatoriosTheme { AccesoApi4(sesion, cuenta::ingresar) }
    else key(uid, sesion.generacion) {
        // El ViewModelStore y el NavController pertenecen a esta sesión, nunca a la anterior.
        val propietario = remember { object : ViewModelStoreOwner { override val viewModelStore = almacen } }
        CompositionLocalProvider(LocalViewModelStoreOwner provides propietario) {
            val app = LocalContext.current.applicationContext as AplicacionRecordatorios
            val repo = remember(uid) { app.repositorioPara(uid) }
            NavegacionRecordatorios(repo, sesion.correo, uid, cuenta::salir)
        }
    }
}
@Composable
private fun AccesoApi4(sesion: SesionUiState, enviar: (String, String, Boolean) -> Unit) {
    var correo by remember { mutableStateOf("") }
    // La contraseña queda solo en memoria de la pantalla, no en estado guardado ni preferencias.
    var clave by remember { mutableStateOf("") }
    var registro by remember { mutableStateOf(false) }
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp)
            .verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Recordatorios", style = MaterialTheme.typography.headlineMedium)
            Text(if(registro) "Crear cuenta" else "Iniciar sesión", style = MaterialTheme.typography.titleLarge)
            Text("Ingresá con tu cuenta para consultar y sincronizar tus recordatorios.")
            OutlinedTextField(correo, { correo = it }, Modifier.fillMaxWidth(), enabled = !sesion.procesando,
                singleLine = true, label = { Text("Correo electrónico") })
            OutlinedTextField(clave, { clave = it }, Modifier.fillMaxWidth(), enabled = !sesion.procesando,
                singleLine = true, label = { Text("Contraseña") }, visualTransformation = PasswordVisualTransformation())
            if(registro) Text("Utilizá al menos 6 caracteres.", style = MaterialTheme.typography.bodySmall)
            sesion.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if(sesion.procesando) { CircularProgressIndicator(); Text("Procesando acceso…") }
            Button({ enviar(correo, clave, registro); clave = "" }, enabled = !sesion.procesando &&
                correo.trim().contains('@') && clave.length >= 6) { Text(if(registro) "Registrarme" else "Ingresar") }
            TextButton({ registro = !registro; clave = "" }, enabled = !sesion.procesando) {
                Text(if(registro) "Ya tengo cuenta" else "Crear una cuenta")
            }
            Text("Versión ${BuildConfig.VERSION_NAME} · ${BuildConfig.AMBIENTE}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
@Composable
fun CuentaApi4(correo: String, uid: String, repo: RepositorioFirebase, salir: () -> Unit, volver: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    var otroUid by remember { mutableStateOf("") }
    var resultado by remember { mutableStateOf<String?>(null) }
    var probando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Mi cuenta", style = MaterialTheme.typography.headlineSmall)
            Text(correo)
            Text("Identificador de cuenta: $uid")
            Text("Versión ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.AMBIENTE}")
            Text("Al cerrar sesión, los datos de esta cuenta quedan guardados en el almacenamiento privado del teléfono. Se muestran nuevamente al ingresar con la misma cuenta. Otra cuenta utiliza una base separada.")
            OutlinedButton({ confirmar = true }) { Text("Cerrar sesión") }
            HorizontalDivider()
            Text("Comprobar permisos", style = MaterialTheme.typography.titleMedium)
            Text("Ingresá el identificador de la otra cuenta de prueba. El servicio debe rechazar la lectura de sus recordatorios.")
            OutlinedTextField(otroUid, { otroUid = it }, Modifier.fillMaxWidth(), singleLine = true,
                enabled = !probando, label = { Text("UID de la otra cuenta") })
            Button({
                probando = true; resultado = null
                scope.launch {
                    try { resultado = repo.probarAcceso(otroUid) }
                    catch(e: CancellationException) { throw e }
                    catch(_: Exception) { resultado = "No se pudo completar la prueba. Verificá la conexión y reintentá." }
                    finally { probando = false }
                }
            }, enabled = !probando && otroUid.isNotBlank() && otroUid.trim() != uid && '/' !in otroUid) {
                Text("Probar acceso a otra cuenta")
            }
            if(probando) CircularProgressIndicator()
            resultado?.let { Text(it) }
            OutlinedButton(volver) { Text("Volver") }
        }
    }
    if(confirmar) AlertDialog(onDismissRequest = { confirmar = false }, title = { Text("Cerrar sesión") },
        text = { Text("Los cambios pendientes quedan guardados para esta cuenta y se retomarán al volver a ingresar. ¿Querés cerrar sesión?") },
        confirmButton = { TextButton({ confirmar = false; salir() }) { Text("Cerrar sesión") } },
        dismissButton = { TextButton({ confirmar = false }) { Text("Cancelar") } })
}
