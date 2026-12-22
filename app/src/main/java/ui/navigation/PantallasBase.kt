package ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.randall.mialacena.billing.FeatureLimits
import data.local.AlacenaDatabase
import data.local.ProductoInventario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// =====================================================
//  PANTALLA ALACENA (completa y funcional)
// =====================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAlacena(
    isPro: Boolean = false,
    onSolicitarPro: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val dao = remember(context) { AlacenaDatabase.getDatabase(context).alacenaDao() }
    val scope = rememberCoroutineScope()

    val productos by dao.getAllProductos().collectAsState(initial = emptyList())

    var categoriaSeleccionada by remember { mutableStateOf("Todos") }
    var soloBajoStock by remember { mutableStateOf(false) }
    var mostrarDialogo by remember { mutableStateOf(false) }

    val categorias = listOf("Todos", "Diario", "Frutas y Verduras", "Especias", "Frescos", "Postres")

    val productosBajoStock = remember(productos) {
        productos.filter { it.cantidad <= it.umbralMinimo }
    }

    val productosFiltrados = remember(productos, categoriaSeleccionada, soloBajoStock) {
        productos.filter { prod ->
            val pasaCategoria = categoriaSeleccionada == "Todos" || prod.categoria == categoriaSeleccionada
            val pasaStock = !soloBajoStock || prod.cantidad <= prod.umbralMinimo
            pasaCategoria && pasaStock
        }
    }

    val hayAlertas = productosBajoStock.isNotEmpty()
    val puedeAgregarProducto = FeatureLimits.canAddProduct(productos.size, isPro)
    val mensajeLimite = "Versión Free: límite de ${FeatureLimits.FREE_MAX_PRODUCTS} productos alcanzado. Desbloquea Pro para inventario ilimitado."

    val intentarAbrirAgregar: () -> Unit = {
        if (puedeAgregarProducto) {
            mostrarDialogo = true
        } else {
            onSolicitarPro(mensajeLimite)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Alacena") },
                actions = {
                    if (hayAlertas) {
                        IconButton(onClick = { soloBajoStock = !soloBajoStock }) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Filtrar bajo stock",
                                tint = if (soloBajoStock) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(onClick = intentarAbrirAgregar) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar producto")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = intentarAbrirAgregar,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = categorias.indexOf(categoriaSeleccionada).coerceAtLeast(0),
                edgePadding = 16.dp
            ) {
                categorias.forEach { categoria ->
                    Tab(
                        selected = categoriaSeleccionada == categoria,
                        onClick = { categoriaSeleccionada = categoria },
                        text = { Text(categoria) }
                    )
                }
            }

            if (!isPro) {
                Text(
                    text = "Plan Free: ${productos.size}/${FeatureLimits.FREE_MAX_PRODUCTS} productos usados",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (puedeAgregarProducto) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            AnimatedVisibility(visible = hayAlertas) {
                val nombresBajo = productosBajoStock.take(3).joinToString(", ") { it.nombre }
                val extraCount = (productosBajoStock.size - 3).coerceAtLeast(0)
                val resumenBajo = if (extraCount > 0) {
                    "$nombresBajo y $extraCount más"
                } else {
                    nombresBajo
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${productosBajoStock.size} producto(s) con stock bajo o agotado",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(onClick = { soloBajoStock = !soloBajoStock }) {
                                Text(
                                    text = if (soloBajoStock) "Ver todos" else "Filtrar",
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        Text(
                            text = "Revisar: $resumenBajo",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (productosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = when {
                                soloBajoStock -> "No hay productos con stock bajo en este filtro"
                                categoriaSeleccionada == "Todos" -> "No hay productos en la alacena"
                                else -> "No hay productos en esta categoría"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(productosFiltrados, key = { it.id }) { producto ->
                        val paso = pasoPorUnidad(producto.unidad)
                        ProductoItem(
                            producto = producto,
                            paso = paso,
                            onIncrement = {
                                scope.launch(Dispatchers.IO) {
                                    dao.updateProducto(
                                        producto.copy(
                                            cantidad = producto.cantidad + paso,
                                            fechaActualizacion = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            onDecrement = {
                                if (producto.cantidad > 0.0) {
                                    scope.launch(Dispatchers.IO) {
                                        dao.updateProducto(
                                            producto.copy(
                                                cantidad = (producto.cantidad - paso).coerceAtLeast(0.0),
                                                fechaActualizacion = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            },
                            onDelete = {
                                scope.launch(Dispatchers.IO) {
                                    dao.deleteProducto(producto)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogo) {
        DialogoAgregarProducto(
            onDismiss = { mostrarDialogo = false },
            onConfirm = { nuevoProducto ->
                mostrarDialogo = false
                scope.launch(Dispatchers.IO) {
                    val countActual = dao.getAllProductosSnapshotCountSafe()
                    if (FeatureLimits.canAddProduct(countActual, isPro)) {
                        dao.insertProducto(nuevoProducto)
                    } else {
                        launch(Dispatchers.Main.immediate) {
                            onSolicitarPro(mensajeLimite)
                        }
                    }
                }
            }
        )
    }
}

private suspend fun data.local.AlacenaDao.getAllProductosSnapshotCountSafe(): Int {
    return try {
        var total = 0
        getAllProductos().collect { lista ->
            total = lista.size
            throw StopCollectException()
        }
        total
    } catch (_: StopCollectException) {
        0
    }
}

private class StopCollectException : Throwable()

private fun pasoPorUnidad(unidad: String): Double {
    return when (unidad.trim().lowercase()) {
        "gramos", "g" -> 50.0
        "litros", "l" -> 0.5
        else -> 1.0
    }
}

private fun Double.formatearCantidad(): String {
    return if (this % 1.0 == 0.0) {
        this.toInt().toString()
    } else {
        String.format("%.1f", this)
    }
}

@Composable
private fun ProductoItem(
    producto: ProductoInventario,
    paso: Double,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit
) {
    val esAgotado = producto.cantidad <= 0.0
    val esBajo = producto.cantidad <= producto.umbralMinimo
    val etiquetaEstado = if (esAgotado) "¡Agotado!" else "¡Bajo!"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (esBajo) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${producto.categoria} • Paso: ${paso.formatearCantidad()} ${producto.unidad}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (esBajo) {
                    AssistChip(
                        onClick = {},
                        label = { Text(etiquetaEstado) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            labelColor = MaterialTheme.colorScheme.onError
                        ),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecrement,
                        enabled = producto.cantidad > 0.0
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar")
                    }

                    Text(
                        text = "${producto.cantidad.formatearCantidad()} ${producto.unidad}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    IconButton(onClick = onIncrement) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Mín: ${producto.umbralMinimo.formatearCantidad()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoAgregarProducto(
    onDismiss: () -> Unit,
    onConfirm: (ProductoInventario) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Diario") }
    var cantidadTexto by remember { mutableStateOf("") }
    var unidad by remember { mutableStateOf("unidades") }
    var umbralTexto by remember { mutableStateOf("1") }

    var errorNombre by remember { mutableStateOf(false) }
    var errorCantidad by remember { mutableStateOf(false) }
    var errorUmbral by remember { mutableStateOf(false) }

    val categorias = listOf("Diario", "Frutas y Verduras", "Especias", "Frescos", "Postres")
    val unidades = listOf("unidades", "gramos", "litros", "paquetes")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        nombre = it
                        errorNombre = false
                    },
                    label = { Text("Nombre") },
                    isError = errorNombre,
                    supportingText = { if (errorNombre) Text("El nombre no puede estar vacío") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                var expandedCategoria by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandedCategoria,
                    onExpandedChange = { expandedCategoria = !expandedCategoria }
                ) {
                    OutlinedTextField(
                        value = categoria,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Categoría") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategoria) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategoria,
                        onDismissRequest = { expandedCategoria = false }
                    ) {
                        categorias.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    categoria = cat
                                    expandedCategoria = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = cantidadTexto,
                    onValueChange = {
                        cantidadTexto = it.filter { c -> c.isDigit() || c == '.' }
                        errorCantidad = false
                    },
                    label = { Text("Cantidad") },
                    isError = errorCantidad,
                    supportingText = { if (errorCantidad) Text("Cantidad inválida") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                var expandedUnidad by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandedUnidad,
                    onExpandedChange = { expandedUnidad = !expandedUnidad }
                ) {
                    OutlinedTextField(
                        value = unidad,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unidad") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUnidad) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedUnidad,
                        onDismissRequest = { expandedUnidad = false }
                    ) {
                        unidades.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u) },
                                onClick = {
                                    unidad = u
                                    expandedUnidad = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = umbralTexto,
                    onValueChange = {
                        umbralTexto = it.filter { c -> c.isDigit() || c == '.' }
                        errorUmbral = false
                    },
                    label = { Text("Umbral mínimo de alerta") },
                    isError = errorUmbral,
                    supportingText = { if (errorUmbral) Text("Umbral inválido") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nombreValido = nombre.isNotBlank()
                    val cantidad = cantidadTexto.toDoubleOrNull()
                    val umbral = umbralTexto.toDoubleOrNull()

                    errorNombre = !nombreValido
                    errorCantidad = cantidad == null || cantidad < 0.0
                    errorUmbral = umbral == null || umbral < 0.0

                    if (nombreValido && cantidad != null && umbral != null) {
                        onConfirm(
                            ProductoInventario(
                                nombre = nombre.trim(),
                                categoria = categoria,
                                cantidad = cantidad,
                                unidad = unidad,
                                umbralMinimo = umbral,
                                fechaActualizacion = System.currentTimeMillis()
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

// =====================================================
//  PANTALLAS RESTANTES (stubs para que compile)
// =====================================================

@Composable
fun PantallaFactura() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("Pantalla Factura (próximamente)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun PantallaRecetas() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("Pantalla Recetas (próximamente)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun PantallaHistorial() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("Pantalla Historial (próximamente)", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun PantallaFamilia() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("Pantalla Familia (próximamente)", style = MaterialTheme.typography.headlineSmall)
    }
}