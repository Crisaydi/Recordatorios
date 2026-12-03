package com.example.recordatorios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun TarjetaRecordatorio(
    recordatorio: Recordatorio,
    onSeleccionar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onSeleccionar,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = recordatorio.titulo,
                style = MaterialTheme.typography.titleMedium
            )
            Text("Categoría: ${recordatorio.categoria.nombre}")
            Text("Prioridad: ${recordatorio.prioridad.etiqueta}")
            Text("Estado: ${recordatorio.estado.etiqueta}")
        }
    }
}

@Composable
fun MensajeEstado(
    mensaje: String,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    textoAccion: String? = null,
    onAccion: () -> Unit = {}
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator()
        }

        Text(text = mensaje)

        if (textoAccion != null) {
            Button(onClick = onAccion) {
                Text(textoAccion)
            }
        }
    }
}

@Composable
fun CampoFormulario(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    mensajeError: String?,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    unaLinea: Boolean = true
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        label = { Text(etiqueta) },
        enabled = habilitado,
        singleLine = unaLinea,
        isError = mensajeError != null,
        supportingText = {
            if (mensajeError != null) {
                Text(mensajeError)
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (mensajeError != null) {
                    error(mensajeError)
                }
            }
    )
}

