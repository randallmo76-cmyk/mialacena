package ui.navigation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PantallaAlacena() {
    ContenedorPantallaBase(
        titulo = "Mi Alacena y Frescos",
        subtitulo = "Aquí verás tu diario, frutas, verduras, especias, frescos y alertas de lo que se va acabando."
    )
}

@Composable
fun PantallaFactura() {
    ContenedorPantallaBase(
        titulo = "Escanear Factura",
        subtitulo = "Toma foto al recibo del súper para cargar productos al inventario automáticamente."
    )
}

@Composable
fun PantallaRecetas() {
    ContenedorPantallaBase(
        titulo = "Recetas del Día",
        subtitulo = "Desayuno, almuerzo y cena con cantidades exactas según lo que tienes en casa."
    )
}

@Composable
fun PantallaHistorial() {
    ContenedorPantallaBase(
        titulo = "Historial y Lista del Súper",
        subtitulo = "Revisa compras pasadas, comidas preparadas y arma tu lista inteligente."
    )
}

@Composable
fun PantallaFamilia() {
    ContenedorPantallaBase(
        titulo = "Miembros de la Familia",
        subtitulo = "Registra lo que no le gusta a cada miembro para recibir consejos y cambios al cocinar."
    )
}

@Composable
private fun ContenedorPantallaBase(titulo: String, subtitulo: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = subtitulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}