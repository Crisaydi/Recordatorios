package com.example.recordatorios
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.recordatorios.datos.Tema
import com.example.recordatorios.ui.theme.RecordatoriosTheme

class RecordatoriosViewModelFactory(private val repositorio: RepositorioRecordatorios) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(RecordatoriosViewModel::class.java))
        @Suppress("UNCHECKED_CAST") return RecordatoriosViewModel(repositorio) as T
    }
}
@Composable
fun NavegacionRecordatorios(repositorio: RepositorioFirebase, correo: String, uid: String, salir: () -> Unit) {
    val factory = remember(repositorio) { RecordatoriosViewModelFactory(repositorio) }
    val modelo: RecordatoriosViewModel = viewModel(factory = factory)
    val p by modelo.preferencias.collectAsStateWithLifecycle()
    val mensaje by modelo.mensaje.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val oscuro = when(p.tema) { Tema.OSCURO -> true; Tema.CLARO -> false; Tema.SISTEMA -> isSystemInDarkTheme() }
    RecordatoriosTheme(darkTheme = oscuro) {
        NavHost(nav, startDestination = "listado") {
            composable("listado") {
                val estado by modelo.listado.collectAsStateWithLifecycle()
                val sync by modelo.sincronizacion.collectAsStateWithLifecycle()
                val red by modelo.conectada.collectAsStateWithLifecycle()
                ListadoApi3(estado, sync, red, mensaje,
                    onCrear = { modelo.iniciarCreacion(); nav.navigate("crear") { launchSingleTop = true } },
                    onDetalle = { nav.navigate("detalle/$it") { launchSingleTop = true } },
                    onPreferencias = { nav.navigate("preferencias") { launchSingleTop = true } },
                    onSincronizar = modelo::sincronizar,
                    cuenta = correo, onCuenta = { nav.navigate("cuenta") { launchSingleTop = true } })
            }
            composable("cuenta") { CuentaApi4(correo, uid, repositorio, salir) { nav.popBackStack() } }
            composable("crear") { PantallaFormularioDestino(modelo) { nav.popBackStack() } }
            composable("editar") { PantallaFormularioDestino(modelo) { nav.popBackStack() } }
            composable("preferencias") {
                val aviso by modelo.avisoPreferencias.collectAsStateWithLifecycle()
                PreferenciasApi3(p, aviso, mensaje, modelo::tema, modelo::orden, modelo::completados,
                    modelo::escenario, modelo::datoInvalido) { nav.popBackStack() }
            }
            composable("detalle/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) { entrada ->
                val id = requireNotNull(entrada.arguments).getInt("id")
                LaunchedEffect(id) { modelo.cargarDetalle(id) }
                val detalle by modelo.detalle.collectAsStateWithLifecycle()
                DetalleApi3(detalle, mensaje,
                    onEditar = { modelo.iniciarEdicion(it); nav.navigate("editar") { launchSingleTop = true } },
                    onEstado = modelo::cambiarEstado,
                    onEliminar = { modelo.eliminar(it) { nav.popBackStack() } },
                    onVolver = { nav.popBackStack() })
            }
        }
    }
}
@Composable
private fun PantallaFormularioDestino(modelo: RecordatoriosViewModel, volver: () -> Unit) {
    val e by modelo.formulario.collectAsStateWithLifecycle()
    LaunchedEffect(e.guardadoExitoso) { if(e.guardadoExitoso) volver() }
    FormularioApi3(e, modelo::cambiarTitulo, modelo::cambiarDescripcion,
        modelo::cambiarCategoria, modelo::cambiarPrioridad, modelo::guardar, volver)
}
