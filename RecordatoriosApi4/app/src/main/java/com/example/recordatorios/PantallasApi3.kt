package com.example.recordatorios

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.recordatorios.datos.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
private fun Marco(titulo: String, contenido: @Composable (Modifier) -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            contenido(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
@Composable
fun ListadoApi3(estado: ListadoUiState, sync: EstadoSincronizacion, conectada: Boolean,
    mensaje: String?, onCrear: () -> Unit, onDetalle: (Int) -> Unit,
    onPreferencias: () -> Unit, onSincronizar: () -> Unit,
    cuenta: String = "", onCuenta: () -> Unit = {}) {
    Marco("Mis recordatorios") { modifier ->
        Column(modifier) {
            if(cuenta.isNotBlank()) TextButton(onCuenta) { Text("Cuenta: $cuenta") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCrear) { Text("Nuevo") }
                OutlinedButton(onClick = onPreferencias) { Text("Preferencias") }
            }
            Text(if(conectada) "Con conexión" else "Sin conexión · guardado local",
                style = MaterialTheme.typography.labelLarge)
            Text(sync.mensaje, style = MaterialTheme.typography.bodySmall)
            Text("Sincronización en la nube",
                style = MaterialTheme.typography.labelSmall)
            if(sync.trabajando) LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = onSincronizar, enabled = !sync.trabajando) { Text("Sincronizar / Reintentar") }
            mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when(estado) {
                ListadoUiState.Cargando -> CircularProgressIndicator()
                ListadoUiState.Vacio -> Text("No hay recordatorios para mostrar con este filtro.")
                is ListadoUiState.Error -> Text(estado.mensaje, color = MaterialTheme.colorScheme.error)
                is ListadoUiState.ConDatos -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(estado.recordatorios, key = { it.id }) { r ->
                        Card(Modifier.fillMaxWidth().clickable { onDetalle(r.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(r.titulo, style = MaterialTheme.typography.titleMedium)
                                Text("${r.categoria.nombre} · ${r.prioridad.etiqueta}")
                                Text("Estado: ${r.estado.etiqueta}")
                                Text("Fecha: ${fechaTexto(r.fecha)}")
                                Text(r.sincronizacion, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun FormularioApi3(e: FormularioUiState, onTitulo: (String) -> Unit,
    onDescripcion: (String) -> Unit, onCategoria: (Categoria) -> Unit,
    onPrioridad: (Prioridad) -> Unit, onGuardar: () -> Unit, onVolver: () -> Unit) {
    BackHandler(enabled = e.enviando) { }
    Marco(if(e.idEdicion == null) "Nuevo recordatorio" else "Editar recordatorio") { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(e.titulo, onTitulo, Modifier.fillMaxWidth(), enabled = !e.enviando,
                label = { Text("Título") }, isError = e.errorTitulo != null,
                supportingText = { e.errorTitulo?.let { Text(it) } })
            OutlinedTextField(e.descripcion, onDescripcion, Modifier.fillMaxWidth(), enabled = !e.enviando,
                label = { Text("Descripción (opcional)") }, isError = e.errorDescripcion != null,
                supportingText = { Text(e.errorDescripcion ?: "${e.descripcion.length}/200 caracteres") })
            Text("Categoría")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categoriasDisponibles.forEach { categoria ->
                    FilterChip(e.categoria == categoria, { onCategoria(categoria) },
                        enabled = !e.enviando, label = { Text(categoria.nombre) })
                }
            }
            e.errorCategoria?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("Prioridad")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                prioridadesDisponibles.forEach { prioridad ->
                    FilterChip(e.prioridad == prioridad, { onPrioridad(prioridad) },
                        enabled = !e.enviando, label = { Text(prioridad.etiqueta) })
                }
            }
            e.errorPrioridad?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            e.errorGuardado?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if(e.enviando) CircularProgressIndicator()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onGuardar, enabled = e.puedeGuardar) { Text("Guardar") }
                OutlinedButton(onVolver, enabled = !e.enviando) { Text("Cancelar") }
            }
            Text("El registro se guarda primero en el teléfono, incluso sin conexión.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
@Composable
fun DetalleApi3(estado: DetalleUiState, mensaje: String?, onEditar: (Recordatorio) -> Unit,
    onEstado: (Int) -> Unit, onEliminar: (Int) -> Unit, onVolver: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    Marco("Detalle del recordatorio") { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when(estado) {
                DetalleUiState.Cargando -> CircularProgressIndicator()
                is DetalleUiState.Error -> Text(estado.mensaje)
                is DetalleUiState.ConDatos -> {
                    val r = estado.recordatorio
                    Text(r.titulo, style = MaterialTheme.typography.headlineSmall)
                    Text("Identificador: ${r.id}")
                    Text("Categoría: ${r.categoria.nombre}")
                    Text("Prioridad: ${r.prioridad.etiqueta}")
                    Text("Estado: ${r.estado.etiqueta}")
                    Text("Fecha: ${fechaTexto(r.fecha)}")
                    Text("Descripción: ${r.descripcion ?: "Sin descripción"}")
                    Text(r.sincronizacion)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ onEditar(r) }) { Text("Editar") }
                        OutlinedButton({ onEstado(r.id) }) {
                            Text(if(r.estado == EstadoRecordatorio.Completado) "Marcar pendiente" else "Completar")
                        }
                    }
                    TextButton({ confirmar = true }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                    if(confirmar) AlertDialog(onDismissRequest = { confirmar = false },
                        title = { Text("Eliminar recordatorio") }, text = { Text("¿Querés eliminar este recordatorio?") },
                        confirmButton = { TextButton({ confirmar = false; onEliminar(r.id) }) { Text("Eliminar") } },
                        dismissButton = { TextButton({ confirmar = false }) { Text("Cancelar") } })
                }
            }
            mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedButton(onVolver) { Text("Volver") }
        }
    }
}
@Composable
fun PreferenciasApi3(p: Preferencias, aviso: String?, mensaje: String?, onTema: (Tema) -> Unit,
    onOrden: (Orden) -> Unit, onCompletados: (Boolean) -> Unit,
    onEscenario: (EscenarioRed) -> Unit, onInvalido: () -> Unit, onVolver: () -> Unit) {
    var escenario by remember { mutableStateOf(EscenarioRed.NORMAL) }
    Marco("Preferencias") { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tema visual")
            Tema.entries.forEach { t ->
                Row(Modifier.clickable { onTema(t) }) {
                    RadioButton(p.tema == t, { onTema(t) }); Text(t.name.lowercase().replaceFirstChar { it.uppercase() }, Modifier.padding(top = 12.dp))
                }
            }
            Text("Orden del listado")
            Orden.entries.forEach { o ->
                Row(Modifier.clickable { onOrden(o) }) {
                    RadioButton(p.orden == o, { onOrden(o) }); Text(o.name.lowercase().replaceFirstChar { it.uppercase() }, Modifier.padding(top = 12.dp))
                }
            }
            Row {
                Switch(p.mostrarCompletados, onCompletados)
                Text("Mostrar completados", Modifier.padding(12.dp))
            }
            aviso?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("Las preferencias se conservan al cerrar la aplicación.")
            HorizontalDivider()
            if(BuildConfig.API_SIMULADA) {
                Text("Pruebas del servicio simulado", style = MaterialTheme.typography.titleSmall)
                Text("Seleccioná un escenario y luego usá Sincronizar en el listado.")
                EscenarioRed.entries.forEach { s ->
                    Row(Modifier.clickable { escenario = s; onEscenario(s) }) {
                        RadioButton(escenario == s, { escenario = s; onEscenario(s) })
                        Text(when(s) { EscenarioRed.NORMAL -> "Normal"; EscenarioRed.SERVIDOR -> "HTTP 503";
                            EscenarioRed.SOLICITUD -> "HTTP 400"; EscenarioRed.TIMEOUT -> "Timeout" }, Modifier.padding(top = 12.dp))
                    }
                }
            }
            TextButton(onInvalido) { Text("Probar preferencia desconocida") }
            OutlinedButton(onVolver) { Text("Volver") }
        }
    }
}
private fun fechaTexto(fecha: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(fecha))
