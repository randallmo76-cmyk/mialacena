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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import data.local.AlacenaDatabase
import data.local.ComidaHistorial
import familia.FamiliaScreen
import historial.HistorialScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import recetas.RecetasScreen
import recetas.ViverDisponible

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
                val scope = rememberCoroutineScope()

                FacturaScannerScreen(
                    onGuardarItemsEnBaseDatos = { itemsAprobados, tipoDoc ->
                        scope.launch(Dispatchers.IO) {
                            itemsAprobados.forEach { item ->
                                android.util.Log.d(
                                    "MiAlacenaOCR",
                                    "Listo para guardar (${tipoDoc.etiqueta}): ${item.nombre} - ${item.cantidad} ${item.unidad} - Precio: ${item.precioTotal}"
                                )
                            }
                        }
                    }
                )
            }
            composable(DestinoApp.Recetas.ruta) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val dao = remember(context) {
                    AlacenaDatabase.getDatabase(context).alacenaDao()
                }
                val productosInventario by dao.getAllProductos().collectAsState(initial = emptyList())
                val miembrosFamilia by dao.getAllFamilia().collectAsState(initial = emptyList())

                val viveres = remember(productosInventario) {
                    productosInventario.map { prod ->
                        ViverDisponible(
                            nombre = prod.nombre,
                            cantidad = prod.cantidad,
                            unidad = prod.unidad,
                            categoria = prod.categoria
                        )
                    }
                }

                val restriccionesFamilia = remember(miembrosFamilia) {
                    miembrosFamilia
                        .flatMap { miembro ->
                            (miembro.ingredientesRechazados + "," + miembro.alergias)
                                .split(",")
                        }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                }

                val preferenciasFamilia = remember(miembrosFamilia) {
                    miembrosFamilia
                        .flatMap { miembro -> miembro.preferencias.split(",") }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                }

                RecetasScreen(
                    inventario = viveres,
                    restriccionesFamilia = restriccionesFamilia,
                    preferenciasFamilia = preferenciasFamilia,
                    onConsumirIngredientes = { recetaSeleccionada ->
                        scope.launch(Dispatchers.IO) {
                            val usadosTexto = mutableListOf<String>()

                            recetaSeleccionada.ingredientesEvaluados.forEach { ing ->
                                if (ing.requerido.cantidadNecesaria > 0.0) {
                                    val clave = ing.requerido.nombreClave.trim().lowercase()
                                    val productoMatch = productosInventario.firstOrNull {
                                        it.nombre.lowercase().contains(clave) && it.cantidad > 0.0
                                    }
                                    if (productoMatch != null) {
                                        val nuevaCantidad = (productoMatch.cantidad - ing.requerido.cantidadNecesaria)
                                            .coerceAtLeast(0.0)
                                        dao.updateProducto(
                                            productoMatch.copy(cantidad = nuevaCantidad)
                                        )
                                        usadosTexto.add("${productoMatch.nombre} (${ing.requerido.cantidadNecesaria} ${ing.requerido.unidad})")
                                    }
                                }
                            }

                            dao.insertComidaHistorial(
                                ComidaHistorial(
                                    nombreReceta = recetaSeleccionada.receta.titulo,
                                    tipoComida = recetaSeleccionada.receta.momento.etiqueta,
                                    ingredientesUsados = usadosTexto.joinToString(", ")
                                )
                            )
                        }
                    }
                )
            }
            composable(DestinoApp.Historial.ruta) {
                val context = LocalContext.current
                val dao = remember(context) {
                    AlacenaDatabase.getDatabase(context).alacenaDao()
                }
                val compras by dao.getHistorialCompras().collectAsState(initial = emptyList())
                val comidas by dao.getHistorialComidas().collectAsState(initial = emptyList())

                HistorialScreen(
                    compras = compras,
                    comidas = comidas
                )
            }
            composable(DestinoApp.Familia.ruta) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val dao = remember(context) {
                    AlacenaDatabase.getDatabase(context).alacenaDao()
                }
                val miembros by dao.getAllFamilia().collectAsState(initial = emptyList())

                FamiliaScreen(
                    miembros = miembros,
                    onGuardarMiembro = { miembro ->
                        scope.launch(Dispatchers.IO) {
                            if (miembro.id == 0) {
                                dao.insertMiembroFamilia(miembro)
                            } else {
                                dao.updateMiembroFamilia(miembro)
                            }
                        }
                    },
                    onEliminarMiembro = { miembro ->
                        scope.launch(Dispatchers.IO) {
                            dao.deleteMiembroFamilia(miembro)
                        }
                    }
                )
            }
        }
    }
}