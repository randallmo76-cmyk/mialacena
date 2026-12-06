package recetas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecetasScreen(
    inventario: List<ViverDisponible>,
    restriccionesFamilia: List<String> = emptyList(),
    preferenciasFamilia: List<String> = emptyList(),
    onConsumirIngredientes: (RecetaRecomendada) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var momentoFiltro by remember { mutableStateOf(MomentoComida.TODOS) }
    var recetaDetalle by remember { mutableStateOf<RecetaRecomendada?>(null) }

    val recomendaciones = remember(inventario, momentoFiltro, restriccionesFamilia, preferenciasFamilia) {
        RecetasMotor.recomendar(
            inventario = inventario,
            momentoSeleccionado = momentoFiltro,
            restriccionesFamilia = restriccionesFamilia,
            preferenciasFamilia = preferenciasFamilia
        )
    }

    val listasParaHacer = recomendaciones.count { it.estaCompleta }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Recetas según tu alacena",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (inventario.isEmpty()) {
                "Tu alacena está vacía. Agrega víveres en Alacena o escanea una factura para recibir ideas."
            } else {
                "$listasParaHacer recetas listas con tus${inventario.size} víveres registrados"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MomentoComida.entries) { momento ->
                FilterChip(
                    selected = momentoFiltro == momento,
                    onClick = { momentoFiltro = momento },
                    label = { Text(momento.etiqueta) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(recomendaciones, key = { it.receta.id }) { item ->
                RecetaCard(
                    item = item,
                    onVerPasos = { recetaDetalle = item },
                    onPreparar = { onConsumirIngredientes(item) }
                )
            }
        }
    }

    recetaDetalle?.let { seleccionada ->
        AlertDialog(
            onDismissRequest = { recetaDetalle = null },
            title = { Text(seleccionada.receta.titulo) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${seleccionada.receta.momento.etiqueta} •${seleccionada.receta.tiempoMinutos} min",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!seleccionada.bloqueadaPorFamilia && seleccionada.coincideConPreferencia) {
                        Text(
                            text = "Coincide con las preferencias de la familia",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = seleccionada.receta.pasosResumen,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { recetaDetalle = null }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
private fun RecetaCard(
    item: RecetaRecomendada,
    onVerPasos: () -> Unit,
    onPreparar: () -> Unit
) {
    val estadoTexto = when {
        item.bloqueadaPorFamilia -> item.motivoBloqueo ?: "Bloqueada"
        item.estaCompleta -> "Lista para preparar"
        else -> "Faltan ingredientes"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (item.estaCompleta) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.receta.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${item.receta.momento.etiqueta} •${item.receta.tiempoMinutos} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!item.bloqueadaPorFamilia && item.coincideConPreferencia) {
                        Text(
                            text = "★ Preferencia familiar",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                AssistChip(
                    onClick = {},
                    label = { Text(estadoTexto) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item.ingredientesEvaluados.forEach { ing ->
                    val marca = if (ing.tieneSuficiente) "✓" else "•"
                    val det = "${ing.requerido.nombreClave.trim().replaceFirstChar { it.uppercase() }} " +
                            "(necesitas ${ing.requerido.cantidadNecesaria.formatClean()}${ing.requerido.unidad}, " +
                            "tienes ${ing.disponibleCantidad.formatClean()})"
                    Text(
                        text = "$marca$det",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ing.tieneSuficiente) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onVerPasos) {
                    Text("Ver preparación")
                }
                if (item.estaCompleta) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onPreparar) {
                        Text("Preparar y descontar")
                    }
                }
            }
        }
    }
}

private fun Double.formatClean(): String {
    return if (this % 1.0 == 0.0) this.toInt().toString() else String.format("%.1f", this)
}