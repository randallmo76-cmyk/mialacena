package ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.randall.mialacena.billing.BillingUiState
import com.randall.mialacena.billing.FeatureLimits
import com.randall.mialacena.billing.ProHeaderButton
import com.randall.mialacena.billing.ProPaywallDialog
import data.local.AlacenaDatabase
import data.local.ComidaHistorial
import data.local.CompraHistorial
import data.local.ProductoInventario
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
fun AppNavigation(
    database: AlacenaDatabase = AlacenaDatabase.getDatabase(LocalContext.current),
    billingState: BillingUiState = BillingUiState(),
    onBuyPro: () -> Unit = {},
    onRestorePro: () -> Unit = {},
    onClearBillingMessage: () -> Unit = {}
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val dao = remember(database) { database.alacenaDao() }

    val prefs = remember(context) {
        context.getSharedPreferences("mialacena_free_limits", Context.MODE_PRIVATE)
    }
    var usedOcrScans by remember {
        mutableIntStateOf(prefs.getInt("used_ocr_scans", 0))
    }

    var paywallReason by remember { mutableStateOf<String?>(null) }

    val productosInventario by dao.getAllProductos().collectAsState(initial = emptyList())
    val miembrosFamilia by dao.getAllFamilia().collectAsState(initial = emptyList())

    val destinos = listOf(
        DestinoApp.Alacena,
        DestinoApp.Factura,
        DestinoApp.Recetas,
        DestinoApp.Historial,
        DestinoApp.Familia
    )

    Scaffold(
        topBar = {
            Surface(
                tonalElevation = 1.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (billingState.isPro) "Mi Alacena PRO" else "Mi Alacena (Free)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    ProHeaderButton(
                        isPro = billingState.isPro,
                        priceText = billingState.priceText,
                        onClick = {
                            onClearBillingMessage()
                            paywallReason = "Desbloquea inventario ilimitado, escaneo OCR sin límites y familia completa."
                        }
                    )
                }
            }
        },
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
                            if (destino == DestinoApp.Factura &&
                                !FeatureLimits.canScanReceipt(usedOcrScans, billingState.isPro)
                            ) {
                                paywallReason = "Alcanzaste el límite gratuito de ${FeatureLimits.FREE_MAX_OCR_SCANS} escaneos OCR."
                                return@NavigationBarItem
                            }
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
            composable(DestinoApp.Alacena.ruta) {
                PantallaAlacena(
                    isPro = billingState.isPro,
                    onSolicitarPro = { motivo ->
                        onClearBillingMessage()
                        paywallReason = motivo
                    }
                )
            }
            composable(DestinoApp.Factura.ruta) {
                FacturaScannerScreen(
                    isPro = billingState.isPro,
                    productosActualesCount = productosInventario.size,
                    onLimiteAlcanzado = { motivo ->
                        onClearBillingMessage()
                        paywallReason = motivo
                    },
                    onGuardarItemsEnBaseDatos = { itemsAprobados, tipoDoc ->
                        if (itemsAprobados.isEmpty()) return@FacturaScannerScreen

                        if (!billingState.isPro) {
                            usedOcrScans += 1
                            prefs.edit().putInt("used_ocr_scans", usedOcrScans).apply()
                        }

                        scope.launch(Dispatchers.IO) {
                            val ahora = System.currentTimeMillis()
                            var totalInventario = productosInventario.size
                            var guardadosNuevosOActualizados = 0
                            var omitidosPorLimite = false
                            var montoTotal = 0.0

                            val mapaExistentes = productosInventario
                                .associateBy { it.nombre.trim().lowercase() }
                                .toMutableMap()

                            itemsAprobados.forEach { item ->
                                val nombreLimpio = item.nombre.trim()
                                if (nombreLimpio.isEmpty()) return@forEach

                                val clave = nombreLimpio.lowercase()
                                val cantidadValida = item.cantidad.coerceAtLeast(0.0)
                                val unidadLimpia = item.unidad.trim().ifEmpty { "unidades" }
                                montoTotal += item.precioTotal ?: 0.0

                                val existente = mapaExistentes[clave]
                                if (existente != null) {
                                    val actualizado = existente.copy(
                                        cantidad = existente.cantidad + cantidadValida,
                                        fechaActualizacion = ahora
                                    )
                                    dao.updateProducto(actualizado)
                                    mapaExistentes[clave] = actualizado
                                    guardadosNuevosOActualizados += 1
                                } else if (FeatureLimits.canAddProduct(totalInventario, billingState.isPro)) {
                                    val nuevo = ProductoInventario(
                                        nombre = nombreLimpio,
                                        categoria = "Diario",
                                        cantidad = cantidadValida,
                                        unidad = unidadLimpia,
                                        umbralMinimo = 1.0,
                                        fechaActualizacion = ahora
                                    )
                                    dao.insertProducto(nuevo)
                                    mapaExistentes[clave] = nuevo
                                    totalInventario += 1
                                    guardadosNuevosOActualizados += 1
                                } else {
                                    omitidosPorLimite = true
                                }
                            }

                            if (guardadosNuevosOActualizados > 0) {
                                val detalle = itemsAprobados.joinToString(", ") { item ->
                                    val cant = if (item.cantidad % 1.0 == 0.0) {
                                        item.cantidad.toInt().toString()
                                    } else {
                                        String.format("%.1f", item.cantidad)
                                    }
                                    "${item.nombre.trim()} ($cant ${item.unidad.trim().ifEmpty { "unidades" }})"
                                }
                                dao.insertCompraHistorial(
                                    CompraHistorial(
                                        fecha = ahora,
                                        tienda = tipoDoc.etiqueta,
                                        total = montoTotal,
                                        detalleProductos = detalle
                                    )
                                )
                            }

                            if (omitidosPorLimite && !billingState.isPro) {
                                launch(Dispatchers.Main.immediate) {
                                    onClearBillingMessage()
                                    paywallReason = "Versión Free: se alcanzó el límite de ${FeatureLimits.FREE_MAX_PRODUCTS} productos nuevos. Desbloquea Pro para agregar el resto."
                                }
                            }
                        }
                    }
                )
            }
            composable(DestinoApp.Recetas.ruta) {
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
                val compras by dao.getHistorialCompras().collectAsState(initial = emptyList())
                val comidas by dao.getHistorialComidas().collectAsState(initial = emptyList())
                HistorialScreen(
                    compras = compras,
                    comidas = comidas
                )
            }
            composable(DestinoApp.Familia.ruta) {
                FamiliaScreen(
                    miembros = miembrosFamilia,
                    onGuardarMiembro = { miembro ->
                        val esNuevo = miembro.id == 0
                        if (esNuevo && !FeatureLimits.canAddFamilyMember(miembrosFamilia.size, billingState.isPro)) {
                            onClearBillingMessage()
                            paywallReason = "Versión Free: máximo ${FeatureLimits.FREE_MAX_FAMILY_MEMBERS} integrante en Familia."
                            return@FamiliaScreen
                        }
                        scope.launch(Dispatchers.IO) {
                            if (esNuevo) {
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

    if (paywallReason != null) {
        ProPaywallDialog(
            billingState = billingState,
            reasonText = paywallReason.orEmpty(),
            onDismiss = { paywallReason = null },
            onBuyClick = onBuyPro,
            onRestoreClick = onRestorePro
        )
    }
}