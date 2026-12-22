package ui.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.randall.mialacena.billing.FeatureLimits
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacturaScannerScreen(
    isPro: Boolean = false,
    productosActualesCount: Int = 0,
    onLimiteAlcanzado: (String) -> Unit = {},
    onGuardarItemsEnBaseDatos: (List<ItemEscaneadoBorrador>, TipoDocumentoEscaneo) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tipoDocumento by remember { mutableStateOf(TipoDocumentoEscaneo.FACTURA_SUPER) }
    var fotosCapturadas by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var uriTemporalFoto by remember { mutableStateOf<Uri?>(null) }
    var procesandoOcr by remember { mutableStateOf(false) }
    var itemsDetectados by remember { mutableStateOf<List<ItemEscaneadoBorrador>>(emptyList()) }
    var mensajeEstado by remember { mutableStateOf<String?>(null) }

    val camaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito && uriTemporalFoto != null) {
            fotosCapturadas = fotosCapturadas + uriTemporalFoto!!
        }
    }

    val permisoCamaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            val nuevaUri = crearArchivoTemporalFoto(context)
            uriTemporalFoto = nuevaUri
            camaraLauncher.launch(nuevaUri)
        } else {
            mensajeEstado = "Se necesita permiso de cámara para escanear facturas y listas."
        }
    }

    fun abrirCamara() {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (tienePermiso) {
            val nuevaUri = crearArchivoTemporalFoto(context)
            uriTemporalFoto = nuevaUri
            camaraLauncher.launch(nuevaUri)
        } else {
            permisoCamaraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escanear Factura o Lista") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "1. ¿Qué vas a escanear?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoDocumentoEscaneo.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipoDocumento == tipo,
                            onClick = { tipoDocumento = tipo },
                            label = { Text(tipo.etiqueta) }
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "2. Captura de fotos (${fotosCapturadas.size} tramo${if (fotosCapturadas.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Si la factura es larga, toma una foto de arriba, luego del medio y luego del final en orden.",
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (fotosCapturadas.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(fotosCapturadas) { index, uri ->
                                    Box {
                                        Card(modifier = Modifier.size(90.dp, 120.dp)) {
                                            AsyncImage(
                                                model = uri,
                                                contentDescription = "Tramo ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        SmallFloatingActionButton(
                                            onClick = {
                                                fotosCapturadas = fotosCapturadas.filterIndexed { i, _ -> i != index }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(26.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Quitar foto", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { abrirCamara() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (fotosCapturadas.isEmpty()) "Tomar foto" else "+ Otro tramo")
                            }
                            if (fotosCapturadas.isNotEmpty()) {
                                FilledTonalButton(
                                    enabled = !procesandoOcr,
                                    onClick = {
                                        scope.launch {
                                            procesandoOcr = true
                                            mensajeEstado = null
                                            try {
                                                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                                                val textos = mutableListOf<String>()
                                                for (uri in fotosCapturadas) {
                                                    val imagen = InputImage.fromFilePath(context, uri)
                                                    val resultado = recognizer.process(imagen).await()
                                                    textos.add(resultado.text)
                                                }
                                                itemsDetectados = FacturaOcrParser.procesarMultiplesTextos(textos, tipoDocumento)
                                                if (itemsDetectados.isEmpty()) {
                                                    mensajeEstado = "No se detectaron productos claros. Intenta con más luz o más cerca."
                                                }
                                            } catch (e: Exception) {
                                                mensajeEstado = "Error al leer imagen: ${e.localizedMessage}"
                                            } finally {
                                                procesandoOcr = false
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.DocumentScanner, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Leer texto")
                                }
                            }
                        }
                    }
                }
            }

            if (procesandoOcr) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("Analizando productos, pesos y precios...")
                    }
                }
            }

            mensajeEstado?.let { msg ->
                item {
                    Text(text = msg, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (itemsDetectados.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "3. Revisa antes de guardar (${itemsDetectados.count { it.seleccionado }})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = {
                                val aprobados = itemsDetectados.filter { it.seleccionado && it.nombre.isNotBlank() }
                                if (aprobados.isEmpty()) {
                                    mensajeEstado = "Selecciona al menos un producto válido para guardar."
                                    return@Button
                                }
                                if (!isPro) {
                                    val cupoRestante = (FeatureLimits.FREE_MAX_PRODUCTS - productosActualesCount).coerceAtLeast(0)
                                    if (cupoRestante == 0) {
                                        onLimiteAlcanzado(
                                            "Versión Free: alcanzaste el límite de ${FeatureLimits.FREE_MAX_PRODUCTS} productos."
                                        )
                                        return@Button
                                    }
                                }
                                onGuardarItemsEnBaseDatos(aprobados, tipoDocumento)
                                fotosCapturadas = emptyList()
                                itemsDetectados = emptyList()
                                mensajeEstado = "¡Guardado en tu Alacena!"
                            }
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Guardar todo")
                        }
                    }
                }

                items(itemsDetectados, key = { it.idTemporal }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.seleccionado,
                                    onCheckedChange = { marcado ->
                                        itemsDetectados = itemsDetectados.map {
                                            if (it.idTemporal == item.idTemporal) it.copy(seleccionado = marcado) else it
                                        }
                                    }
                                )
                                OutlinedTextField(
                                    value = item.nombre,
                                    onValueChange = { nuevoNombre ->
                                        itemsDetectados = itemsDetectados.map {
                                            if (it.idTemporal == item.idTemporal) it.copy(nombre = nuevoNombre) else it
                                        }
                                    },
                                    label = { Text("Producto") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = item.cantidad.toString(),
                                    onValueChange = { nuevaCant ->
                                        val num = nuevaCant.replace(",", ".").toDoubleOrNull() ?: item.cantidad
                                        itemsDetectados = itemsDetectados.map {
                                            if (it.idTemporal == item.idTemporal) it.copy(cantidad = num) else it
                                        }
                                    },
                                    label = { Text("Cant/Peso") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = item.unidad,
                                    onValueChange = { nuevaUnidad ->
                                        itemsDetectados = itemsDetectados.map {
                                            if (it.idTemporal == item.idTemporal) it.copy(unidad = nuevaUnidad) else it
                                        }
                                    },
                                    label = { Text("Unidad (unidades, gramos, litros)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.precioTotal != null) {
                                    Text(
                                        text = "₡${item.precioTotal.toInt()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun crearArchivoTemporalFoto(context: Context): Uri {
    val directorio = File(context.cacheDir, "escaneos_factura").apply { mkdirs() }
    val archivo = File(directorio, "tramo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        archivo
    )
}