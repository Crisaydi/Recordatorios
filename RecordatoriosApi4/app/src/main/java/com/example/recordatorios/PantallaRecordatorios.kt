package com.example.recordatorios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PantallaRecordatorios(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Mis recordatorios",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${categoriasSinRepetir.size} categorías · " +
                            "${recordatoriosPendientes.size} pendientes · " +
                            "${recordatoriosPrioridadAlta.size} de prioridad alta"
                )
            }
        }

        items(recordatoriosSimulados, key = { it.id }) { recordatorio ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = recordatorio.titulo,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Categoría: " +
                                (etiquetasPorCategoria[recordatorio.categoria]
                                    ?: recordatorio.categoria.nombre)
                    )
                    Text(text = "Prioridad: ${recordatorio.prioridad.etiqueta}")
                    Text(text = "Estado: ${recordatorio.estado.etiqueta}")

                    recordatorio.descripcion?.let { descripcion ->
                        Text(text = descripcion)
                    }
                }
            }
        }
    }
}

