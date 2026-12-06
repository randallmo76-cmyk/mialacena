package ui.navigation
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.Context
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

sealed class DestinoApp(val ruta: String, val titulo: String, val icono: ImageVector) {
    data object Alacena : DestinoApp("alacena", "Alacena", Icons.Default.Kitchen)
    data object Factura : DestinoApp("factura", "Factura", Icons.Default.CameraAlt)
    data object Recetas : DestinoApp("recetas", "Recetas", Icons.Default.RestaurantMenu)
    data object Historial : DestinoApp("historial", "Historial", Icons.Default.History)
    data object Familia : DestinoApp("familia", "Familia", Icons.Default.Group)
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val destinos = listOf(
        DestinoApp.Alacena,
        DestinoApp.Factura,
        DestinoApp.Recetas,
        DestinoApp.Historial,
        DestinoApp.Familia
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                destinos.forEach { destino ->
                    val seleccionado = currentDestination?.hierarchy?.any { it.route == destino.ruta } == true
                    NavigationBarItem(
                        icon = { Icon(destino.icono, contentDescription = destino.titulo) },
                        label = { Text(destino.titulo, maxLines = 1) },
                        selected = seleccionado,
                        onClick = {
                            navController.navigate(destino.ruta) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DestinoApp.Alacena.ruta,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DestinoApp.Alacena.ruta) { PantallaAlacena() }
            composable(DestinoApp.Factura.ruta) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                FacturaScannerScreen(
                    onGuardarItemsEnBaseDatos = { itemsAprobados, tipoDoc ->
                        scope.launch(Dispatchers.IO) {
                            // TODO: Reemplaza este bloque con tu inserción real en Room DAO
                            // Ejemplo de cómo recorrer cada producto aprobado:
                            // val dao = MiBaseDeDatos.getInstance(context).alacenaDao()
                            itemsAprobados.forEach { item ->
                                // Aquí guardas item.nombre, item.cantidad, item.unidad,
                                // item.categoriaSugerida, item.precioTotal y un umbral por defecto
                                android.util.Log.d(
                                    "MiAlacenaOCR",
                                    "Listo para guardar (${tipoDoc.etiqueta}): ${item.nombre} - ${item.cantidad} ${item.unidad} - Precio: ${item.precioTotal}"
                                )
                            }
                        }
                    }
                )
            }
            composable(DestinoApp.Recetas.ruta) { PantallaRecetas() }
            composable(DestinoApp.Historial.ruta) { PantallaHistorial() }
            composable(DestinoApp.Familia.ruta) { PantallaFamilia() }
        }
    }
}