package com.example.recordatorios

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListadoApi2(
    estado: ListadoUiState,
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (Int) -> Unit,
    onReintentar: () -> Unit,
    onSimularVacio: () -> Unit,
    onSimularError: () -> Unit,
    onSimularCarga: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = { Text("Mis recordatorios") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCrearRecordatorio) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onReintentar) {
                    Text("Ver datos")
                }
                TextButton(onClick = onSimularVacio) {
                    Text("Vacío")
                }
                TextButton(onClick = onSimularError) {
                    Text("Error")
                }
                TextButton(onClick = onSimularCarga) {
                    Text("Carga")
                }
            }

            when (estado) {
                ListadoUiState.Cargando -> {
                    MensajeEstado(
                        mensaje = "Cargando recordatorios…",
                        cargando = true
                    )
                }

                ListadoUiState.Vacio -> {
                    MensajeEstado(
                        mensaje = "Todavía no existen recordatorios.",
                        textoAccion = "Crear recordatorio",
                        onAccion = onCrearRecordatorio
                    )
                }

                is ListadoUiState.Error -> {
                    MensajeEstado(
                        mensaje = estado.mensaje,
                        textoAccion = "Reintentar",
                        onAccion = onReintentar
                    )
                }

                is ListadoUiState.ConDatos -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = estado.recordatorios,
                            key = { it.id }
                        ) { recordatorio ->
                            TarjetaRecordatorio(
                                recordatorio = recordatorio,
                                onSeleccionar = {
                                    onRecordatorioClick(recordatorio.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectorFormulario(
    etiqueta: String,
    opciones: List<String>,
    seleccionado: String?,
    mensajeError: String?,
    onSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (mensajeError != null) {
                    error(mensajeError)
                }
            },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.titleSmall
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            opciones.forEachIndexed { indice, texto ->
                FilterChip(
                    selected = seleccionado == texto,
                    onClick = { onSeleccionar(indice) },
                    enabled = habilitado,
                    label = { Text(texto) }
                )
            }
        }

        if (mensajeError != null) {
            Text(
                text = mensajeError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCreacionApi2(
    estado: FormularioUiState,
    onTituloChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onCategoriaChange: (Categoria) -> Unit,
    onPrioridadChange: (Prioridad) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
    onSimularFallo: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = estado.enviando) {
        // Se espera el resultado del envío antes de salir.
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = { Text("Nuevo recordatorio") })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CampoFormulario(
                valor = estado.titulo,
                onValorChange = onTituloChange,
                etiqueta = "Título",
                mensajeError = estado.errorTitulo,
                habilitado = !estado.enviando
            )

            CampoFormulario(
                valor = estado.descripcion,
                onValorChange = onDescripcionChange,
                etiqueta = "Descripción (opcional)",
                mensajeError = estado.errorDescripcion,
                habilitado = !estado.enviando,
                unaLinea = false
            )

            Text(
                text = "${estado.descripcion.length}/200 caracteres",
                style = MaterialTheme.typography.bodySmall
            )

            SelectorFormulario(
                etiqueta = "Categoría",
                opciones = categoriasDisponibles.map { it.nombre },
                seleccionado = estado.categoria?.nombre,
                mensajeError = estado.errorCategoria,
                onSeleccionar = {
                    onCategoriaChange(categoriasDisponibles[it])
                },
                habilitado = !estado.enviando
            )

            SelectorFormulario(
                etiqueta = "Prioridad",
                opciones = prioridadesDisponibles.map { it.etiqueta },
                seleccionado = estado.prioridad?.etiqueta,
                mensajeError = estado.errorPrioridad,
                onSeleccionar = {
                    onPrioridadChange(prioridadesDisponibles[it])
                },
                habilitado = !estado.enviando
            )

            estado.errorGuardado?.let { mensaje ->
                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { error(mensaje) }
                )
            }

            if (estado.enviando) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Guardando recordatorio…")
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onGuardar,
                    enabled = estado.puedeGuardar
                ) {
                    Text("Guardar")
                }

                OutlinedButton(
                    onClick = onCancelar,
                    enabled = !estado.enviando
                ) {
                    Text("Cancelar")
                }
            }

            TextButton(
                onClick = onSimularFallo,
                enabled = estado.puedeGuardar
            ) {
                Text("Simular error de guardado")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleApi2(
    estado: DetalleUiState,
    onVolver: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Detalle del recordatorio") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (estado) {
                DetalleUiState.Cargando -> {
                    MensajeEstado(
                        mensaje = "Cargando detalle…",
                        cargando = true
                    )
                }

                is DetalleUiState.Error -> {
                    MensajeEstado(
                        mensaje = estado.mensaje,
                        textoAccion = "Reintentar",
                        onAccion = onReintentar
                    )
                }

                is DetalleUiState.ConDatos -> {
                    val registro = estado.recordatorio

                    Text(
                        text = registro.titulo,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text("Identificador: ${registro.id}")
                    Text("Categoría: ${registro.categoria.nombre}")
                    Text("Prioridad: ${registro.prioridad.etiqueta}")
                    Text("Estado: ${registro.estado.etiqueta}")
                    Text(
                        "Descripción: " +
                                (registro.descripcion ?: "Sin descripción")
                    )
                }
            }

            OutlinedButton(onClick = onVolver) {
                Text("Volver")
            }
        }
    }
}

