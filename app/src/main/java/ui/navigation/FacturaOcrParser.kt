package ui.navigation

import java.util.Locale

enum class TipoDocumentoEscaneo(val etiqueta: String) {
    FACTURA_SUPER("Factura de Súper"),
    LISTA_FERIA("Lista Frutas/Verduras")
}

data class ItemEscaneadoBorrador(
    val idTemporal: Int,
    val nombre: String,
    val cantidad: Double,
    val unidad: String,
    val precioTotal: Double?,
    val categoriaSugerida: String,
    val seleccionado: Boolean = true
)

object FacturaOcrParser {

    private val palabrasIgnoradas = listOf(
        "subtotal", "sub-total", "total", "iva", "impuesto", "descuento",
        "efectivo", "tarjeta", "vuelto", "cambio", "caja", "cajero",
        "factura", "tiquete", "cedula", "juridica", "gracias", "cliente",
        "fecha", "hora", "autorizacion", "clave", "hacienda", "articulos"
    )

    private val regexPeso = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|kilos?|g|gr|gramos?|lb|l|ml|paquetes?|bolsas?)\b""", RegexOption.IGNORE_CASE)
    private val regexPrecioFinal = Regex("""[₡$]?\s*(\d{1,3}(?:[.,]\d{3})*(?:[.,]\d{2})?)\s*[A-Z]?$""")

    fun procesarMultiplesTextos(
        textosPorFoto: List<String>,
        tipo: TipoDocumentoEscaneo
    ): List<ItemEscaneadoBorrador> {
        val lineasUnificadas = mutableListOf<String>()

        for (textoFoto in textosPorFoto) {
            val lineasActuales = textoFoto.lines()
                .map { it.trim() }
                .filter { it.length >= 2 }

            val ultimasPrevias = lineasUnificadas.takeLast(5).map { normalizarParaComparar(it) }
            var indiceInicio = 0

            for (i in lineasActuales.indices.take(5)) {
                val norm = normalizarParaComparar(lineasActuales[i])
                if (norm.length > 4 && ultimasPrevias.contains(norm)) {
                    indiceInicio = i + 1
                }
            }

            lineasUnificadas.addAll(lineasActuales.drop(indiceInicio))
        }

        return if (tipo == TipoDocumentoEscaneo.FACTURA_SUPER) {
            parsearFacturaSupermercado(lineasUnificadas)
        } else {
            parsearListaFeria(lineasUnificadas)
        }
    }

    private fun parsearFacturaSupermercado(lineas: List<String>): List<ItemEscaneadoBorrador> {
        val resultados = mutableListOf<ItemEscaneadoBorrador>()
        var contadorId = 1

        var i = 0
        while (i < lineas.size) {
            val linea = lineas[i]
            val lower = linea.lowercase(Locale.getDefault())

            if (palabrasIgnoradas.any { lower.contains(it) } || linea.all { it.isDigit() || it == '-' || it == '/' }) {
                i++
                continue
            }

            var cantidad = 1.0
            var unidad = "unidades"
            var precio: Double? = null

            regexPrecioFinal.find(linea)?.let { match ->
                precio = limpiarNumero(match.groupValues[1])
            }

            val matchPesoActual = regexPeso.find(linea)
            val matchPesoSiguiente = if (i + 1 < lineas.size) regexPeso.find(lineas[i + 1]) else null

            if (matchPesoActual != null) {
                cantidad = limpiarNumero(matchPesoActual.groupValues[1]) ?: 1.0
                unidad = normalizarUnidad(matchPesoActual.groupValues[2])
            } else if (matchPesoSiguiente != null) {
                cantidad = limpiarNumero(matchPesoSiguiente.groupValues[1]) ?: 1.0
                unidad = normalizarUnidad(matchPesoSiguiente.groupValues[2])
                if (precio == null) {
                    regexPrecioFinal.find(lineas[i + 1])?.let {
                        precio = limpiarNumero(it.groupValues[1])
                    }
                }
                i++
            }

            val nombreLimpio = linea
                .replace(Regex("""^\d{4,}\s+"""), "")
                .replace(regexPeso, "")
                .replace(regexPrecioFinal, "")
                .replace(Regex("""\s+"""), " ")
                .trim()

            if (nombreLimpio.length >= 3 && nombreLimpio.any { it.isLetter() }) {
                resultados.add(
                    ItemEscaneadoBorrador(
                        idTemporal = contadorId++,
                        nombre = capitalizar(nombreLimpio),
                        cantidad = cantidad,
                        unidad = unidad,
                        precioTotal = precio,
                        categoriaSugerida = inferirCategoria(nombreLimpio)
                    )
                )
            }
            i++
        }
        return resultados
    }

    private fun parsearListaFeria(lineas: List<String>): List<ItemEscaneadoBorrador> {
        val resultados = mutableListOf<ItemEscaneadoBorrador>()
        var contadorId = 1

        val entradas = lineas.flatMap { it.split(",") }.map { it.trim() }.filter { it.length >= 2 }

        for (entrada in entradas) {
            var cantidad = 1.0
            var unidad = "unidades"
            var textoRestante = entrada

            val matchPeso = regexPeso.find(textoRestante)
            if (matchPeso != null) {
                cantidad = limpiarNumero(matchPeso.groupValues[1]) ?: 1.0
                unidad = normalizarUnidad(matchPeso.groupValues[2])
                textoRestante = textoRestante.replace(matchPeso.value, "").trim()
            } else {
                val matchInicio = Regex("""^(\d+(?:[.,]\d+)?)\s+(.+)$""").find(textoRestante)
                if (matchInicio != null) {
                    cantidad = limpiarNumero(matchInicio.groupValues[1]) ?: 1.0
                    textoRestante = matchInicio.groupValues[2].trim()
                }
            }

            val nombreLimpio = textoRestante.replace(Regex("""^[-•*]\s*"""), "").trim()
            if (nombreLimpio.length >= 2 && nombreLimpio.any { it.isLetter() }) {
                resultados.add(
                    ItemEscaneadoBorrador(
                        idTemporal = contadorId++,
                        nombre = capitalizar(nombreLimpio),
                        cantidad = cantidad,
                        unidad = unidad,
                        precioTotal = null,
                        categoriaSugerida = "Frutas y Verduras"
                    )
                )
            }
        }
        return resultados
    }

    private fun normalizarUnidad(raw: String): String = when (raw.lowercase()) {
        "kg", "kilo", "kilos", "g", "gr", "gramo", "gramos", "lb" -> "gramos"
        "l", "ml" -> "litros"
        "paquete", "paquetes", "bolsa", "bolsas" -> "paquetes"
        else -> "unidades"
    }

    private fun limpiarNumero(texto: String): Double? {
        val sinComasMiles = if (texto.contains(",") && texto.contains(".")) {
            texto.replace(",", "")
        } else {
            texto.replace(",", ".")
        }
        return sinComasMiles.toDoubleOrNull()
    }

    private fun normalizarParaComparar(s: String): String =
        s.lowercase().replace(Regex("""[^a-z0-9]"""), "")

    private fun capitalizar(s: String): String =
        s.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }

    private fun inferirCategoria(nombre: String): String {
        val n = nombre.lowercase()
        return when {
            listOf("tomate", "papa", "cebolla", "chile", "banano", "manzana", "limon", "aguacate", "culantro", "zanahoria", "repollo", "platano", "piña", "fresa").any { n.contains(it) } -> "Frutas y Verduras"
            listOf("leche", "queso", "yogur", "natilla", "mantequilla", "huevo", "pollo", "carne", "bistec", "pescado", "cerdo", "jamon").any { n.contains(it) } -> "Frescos"
            listOf("comino", "pimienta", "canela", "oregano", "ajo", "sal", "condimento", "curry", "laurel", "sazon").any { n.contains(it) } -> "Especias"
            else -> "Diario"
        }
    }
}