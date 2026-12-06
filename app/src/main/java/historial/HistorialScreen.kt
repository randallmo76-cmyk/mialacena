package historial

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import data.local.ComidaHistorial
import data.local.CompraHistorial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PestanaHistorial(val titulo: String) {
    COMPRAS("Compras"),
    COMIDAS("Comidas")
}

@Composable
fun HistorialScreen(
    compras: List<CompraHistorial>,
    comidas: List<ComidaHistorial>,
    modifier: Modifier = Modifier
) {
    var pestanaActiva by remember { mutableStateOf(PestanaHistorial.COMPRAS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Historial de Mi Alacena",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PestanaHistorial.entries.forEach { pestana ->
                FilterChip(
                    selected = pestanaActiva == pestana,
                    onClick = { pestanaActiva = pestana },
                    label = { Text(pestana.titulo) }
                )
            }
        }

        when (pestanaActiva) {
            PestanaHistorial.COMPRAS -> {
                if (compras.isEmpty()) {
                    Text(
                        text = "Aún no hay compras registradas en el historial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(compras, key = { it.id }) { compra ->
                            CompraHistorialCard(compra)
                        }
                    }
                }
            }

            PestanaHistorial.COMIDAS -> {
                if (comidas.isEmpty()) {
                    Text(
                        text = "Aún no hay comidas preparadas en el historial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(comidas, key = { it.id }) { comida ->
                            ComidaHistorialCard(comida)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompraHistorialCard(compra: CompraHistorial) {
    val titulo = if (compra.tienda.isNotBlank()) compra.tienda else "Compra / Factura"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Fecha: ${formatearFecha(compra.fecha)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (compra.total > 0.0) {
                Text(
                    text = "Total: ${String.format("%.2f", compra.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (compra.detalleProductos.isNotBlank()) {
                Text(
                    text = compra.detalleProductos,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ComidaHistorialCard(comida: ComidaHistorial) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = comida.nombreReceta,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${comida.tipoComida} • ${formatearFecha(comida.fecha)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (comida.ingredientesUsados.isNotBlank()) {
                Text(
                    text = "Ingredientes: ${comida.ingredientesUsados}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun formatearFecha(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formato.format(Date(millis))
}