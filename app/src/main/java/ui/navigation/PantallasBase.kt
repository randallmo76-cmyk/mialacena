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
import data.local.AlacenaDatabase
import data.local.ProductoInventario
import kotlinx.coroutines.launch

// =====================================================
//  PANTALLA ALACENA (completa y funcional)
// =====================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAlacena() {
    val context = LocalContext.current
    val dao = remember { AlacenaDatabase.getDatabase(context).alacenaDao() }
    val scope = rememberCoroutineScope()

    val productos by dao.getAllProductos().collectAsState(initial = emptyList())

    var categoriaSeleccionada by remember { mutableStateOf("Todos") }
    var mostrarDialogo by remember { mutableStateOf(false) }

    val categorias = listOf("Todos", "Diario", "Frutas y Verduras", "Especias", "Frescos")

    val productosFiltrados = remember(productos, categoriaSeleccionada) {
        if (categoriaSeleccionada == "Todos") productos
        else productos.filter { it.categoria == categoriaSeleccionada }
    }

    val hayAlertas = productos.any { it.cantidad <= it.umbralMinimo }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Alacena") },
                actions = {
                    IconButton(onClick = { mostrarDialogo = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar producto")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mostrarDialogo = true },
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
                selectedTabIndex = categorias.indexOf(categoriaSeleccionada),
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

            AnimatedVisibility(visible = hayAlertas) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Hay productos con stock bajo o agotado",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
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
                            text = if (categoriaSeleccionada == "Todos")
                                "No hay productos en la alacena"
                            else
                                "No hay productos en esta categoría",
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
                        ProductoItem(
                            producto = producto,
                            onIncrement = {
                                scope.launch {
                                    dao.updateProducto(
                                        producto.copy(
                                            cantidad = producto.cantidad + 1,
                                            fechaActualizacion = System.currentTimeMillis()
                                        )
                                    )
                                }
                            },
                            onDecrement = {
                                if (producto.cantidad > 0) {
                                    scope.launch {
                                        dao.updateProducto(
                                            producto.copy(
                                                cantidad = (producto.cantidad - 1).coerceAtLeast(0.0),
                                                fechaActualizacion = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            },
                            onDelete = {
                                scope.launch {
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
                scope.launch {
                    dao.insertProducto(nuevoProducto)
                }
                mostrarDialogo = false
            }
        )
    }
}

@Composable
private fun ProductoItem(
    producto: ProductoInventario,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit
) {
    val esBajo = producto.cantidad <= producto.umbralMinimo

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (esBajo)
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            else
                MaterialTheme.colorScheme.surfaceVariant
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
                        text = producto.categoria,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (esBajo) {
                    AssistChip(
                        onClick = {},
                        label = { Text("¡Bajo!") },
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
                        enabled = producto.cantidad > 0
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Restar")
                    }

                    Text(
                        text = "${producto.cantidad.toInt()} ${producto.unidad}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    IconButton(onClick = onIncrement) {
                        Icon(Icons.Default.Add, contentDescription = "Sumar")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Mín: ${producto.umbralMinimo.toInt()}",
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

    val categorias = listOf("Diario", "Frutas y Verduras", "Especias", "Frescos")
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
                    errorCantidad = cantidad == null || cantidad < 0
                    errorUmbral = umbral == null || umbral < 0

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