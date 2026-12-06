package familia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import data.local.MiembroFamilia

@Composable
fun FamiliaScreen(
    miembros: List<MiembroFamilia>,
    onGuardarMiembro: (MiembroFamilia) -> Unit,
    onEliminarMiembro: (MiembroFamilia) -> Unit,
    modifier: Modifier = Modifier
) {
    var editandoId by remember { mutableStateOf<Int?>(null) }
    var nombre by remember { mutableStateOf("") }
    var rechazados by remember { mutableStateOf("") }
    var alergias by remember { mutableStateOf("") }
    var preferencias by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf<String?>(null) }

    fun limpiarFormulario() {
        editandoId = null
        nombre = ""
        rechazados = ""
        alergias = ""
        preferencias = ""
        mensajeError = null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                text = "Familia y restricciones",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Registra qué no comen, alergias o preferencias. Se aplicará al recomendar recetas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (editandoId == null) "Agregar integrante" else "Editar integrante",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = {
                            nombre = it
                            mensajeError = null
                        },
                        label = { Text("Nombre") },
                        placeholder = { Text("Ej: Ana, Carlos...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = rechazados,
                        onValueChange = { rechazados = it },
                        label = { Text("Ingredientes rechazados (separados por coma)") },
                        placeholder = { Text("Ej: cebolla, atún, papaya") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = alergias,
                        onValueChange = { alergias = it },
                        label = { Text("Alergias (separadas por coma)") },
                        placeholder = { Text("Ej: leche, fresa, camarón") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = preferencias,
                        onValueChange = { preferencias = it },
                        label = { Text("Preferencias (opcional)") },
                        placeholder = { Text("Ej: comidas suaves, arroz, frescos") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mensajeError != null) {
                        Text(
                            text = mensajeError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val nombreLimpio = nombre.trim()
                                if (nombreLimpio.isEmpty()) {
                                    mensajeError = "Escribe el nombre del integrante."
                                    return@Button
                                }
                                onGuardarMiembro(
                                    MiembroFamilia(
                                        id = editandoId ?: 0,
                                        nombre = nombreLimpio,
                                        ingredientesRechazados = rechazados.trim(),
                                        alergias = alergias.trim(),
                                        preferencias = preferencias.trim()
                                    )
                                )
                                limpiarFormulario()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (editandoId == null) "Guardar" else "Actualizar")
                        }

                        if (editandoId != null) {
                            OutlinedButton(
                                onClick = { limpiarFormulario() }
                            ) {
                                Text("Cancelar")
                            }
                        }
                    }
                }
            }
        }

        if (miembros.isEmpty()) {
            item {
                Text(
                    text = "Aún no hay integrantes registrados en la familia.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(miembros, key = { it.id }) { miembro ->
                MiembroFamiliaCard(
                    miembro = miembro,
                    onEditar = {
                        editandoId = miembro.id
                        nombre = miembro.nombre
                        rechazados = miembro.ingredientesRechazados
                        alergias = miembro.alergias
                        preferencias = miembro.preferencias
                        mensajeError = null
                    },
                    onEliminar = {
                        if (editandoId == miembro.id) {
                            limpiarFormulario()
                        }
                        onEliminarMiembro(miembro)
                    }
                )
            }
        }
    }
}

@Composable
private fun MiembroFamiliaCard(
    miembro: MiembroFamilia,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = miembro.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (miembro.ingredientesRechazados.isNotBlank()) {
                    Text(
                        text = "No come: ${miembro.ingredientesRechazados}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (miembro.alergias.isNotBlank()) {
                    Text(
                        text = "Alergias: ${miembro.alergias}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (miembro.preferencias.isNotBlank()) {
                    Text(
                        text = "Preferencias: ${miembro.preferencias}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditar) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar ${miembro.nombre}"
                    )
                }
                IconButton(onClick = onEliminar) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar ${miembro.nombre}"
                    )
                }
            }
        }
    }
}