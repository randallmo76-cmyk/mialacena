package recetas

enum class MomentoComida(val etiqueta: String) {
    TODOS("Todos"),
    DESAYUNO("Desayuno"),
    ALMUERZO("Almuerzo"),
    CENA("Cena")
}

data class IngredienteRequerido(
    val nombreClave: String,
    val cantidadNecesaria: Double,
    val unidad: String
)

data class RecetaPlantilla(
    val id: String,
    val titulo: String,
    val momento: MomentoComida,
    val tiempoMinutos: Int,
    val ingredientes: List<IngredienteRequerido>,
    val pasosResumen: String
)

data class IngredienteEvaluado(
    val requerido: IngredienteRequerido,
    val disponibleCantidad: Double,
    val tieneSuficiente: Boolean
)

data class RecetaRecomendada(
    val receta: RecetaPlantilla,
    val ingredientesEvaluados: List<IngredienteEvaluado>,
    val coincidencias: Int,
    val bloqueadaPorFamilia: Boolean,
    val motivoBloqueo: String? = null
) {
    val estaCompleta: Boolean
        get() = !bloqueadaPorFamilia && ingredientesEvaluados.all { it.tieneSuficiente }
}

data class ViverDisponible(
    val nombre: String,
    val cantidad: Double,
    val unidad: String,
    val categoria: String = ""
)

object RecetasMotor {

    private val catalogoBase = listOf(
        RecetaPlantilla(
            id = "gallo_pinto_clasico",
            titulo = "Gallo pinto con huevo",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 15,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("frijol", 1.0, "paquetes"),
                IngredienteRequerido("huevo", 2.0, "unidades")
            ),
            pasosResumen = "Sofríe cebolla o culantro si tienes, mezcla arroz y frijoles cocinados y acompaña con huevos al gusto."
        ),
        RecetaPlantilla(
            id = "tostadas_fruta_leche",
            titulo = "Pan tostado con fruta y café/leche",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("pan", 2.0, "unidades"),
                IngredienteRequerido("leche", 0.25, "litros"),
                IngredienteRequerido("banano", 1.0, "unidades")
            ),
            pasosResumen = "Tuesta el pan, acompaña con rodajas de banano o fruta disponible y sirve con leche o café."
        ),
        RecetaPlantilla(
            id = "revuelto_verduras",
            titulo = "Huevos revueltos con tomate y cebolla",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 12,
            ingredientes = listOf(
                IngredienteRequerido("huevo", 2.0, "unidades"),
                IngredienteRequerido("tomate", 1.0, "unidades"),
                IngredienteRequerido("cebolla", 1.0, "unidades")
            ),
            pasosResumen = "Pica el tomate y la cebolla, sofríe suavemente y agrega los huevos batidos hasta cuajar."
        ),
        RecetaPlantilla(
            id = "casado_rapido",
            titulo = "Plato fuerte con arroz, proteína y ensalada",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 25,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("pollo", 250.0, "gramos"),
                IngredienteRequerido("tomate", 1.0, "unidades")
            ),
            pasosResumen = "Prepara el arroz, cocina el pollo sazonado con especias de la alacena y acompaña con ensalada fresca."
        ),
        RecetaPlantilla(
            id = "pasta_salsa_casera",
            titulo = "Pasta con salsa de tomate y especias",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 20,
            ingredientes = listOf(
                IngredienteRequerido("pasta", 250.0, "gramos"),
                IngredienteRequerido("tomate", 2.0, "unidades"),
                IngredienteRequerido("ajo", 1.0, "unidades")
            ),
            pasosResumen = "Hierve la pasta al dente, prepara una salsa rápida con tomate y ajo triturado y mezcla todo."
        ),
        RecetaPlantilla(
            id = "sopa_verduras_caliente",
            titulo = "Sopa casera de verduras",
            momento = MomentoComida.CENA,
            tiempoMinutos = 25,
            ingredientes = listOf(
                IngredienteRequerido("papa", 2.0, "unidades"),
                IngredienteRequerido("zanahoria", 1.0, "unidades"),
                IngredienteRequerido("apio", 1.0, "unidades")
            ),
            pasosResumen = "Corta las verduras en trozos medianos, cocina en agua o caldo con sal y especias hasta ablandar."
        ),
        RecetaPlantilla(
            id = "sandwich_o_quesadilla",
            titulo = "Cena ligera con pan o tortilla y queso",
            momento = MomentoComida.CENA,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("pan", 2.0, "unidades"),
                IngredienteRequerido("queso", 100.0, "gramos")
            ),
            pasosResumen = "Arma el sándwich o doblada con el queso disponible y dóralo en sartén a fuego suave."
        )
    )

    fun recomendar(
        inventario: List<ViverDisponible>,
        momentoSeleccionado: MomentoComida,
        restriccionesFamilia: List<String> = emptyList()
    ): List<RecetaRecomendada> {
        val restriccionesNormalizadas = restriccionesFamilia
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }

        return catalogoBase
            .filter { receta ->
                momentoSeleccionado == MomentoComida.TODOS || receta.momento == momentoSeleccionado
            }
            .map { receta ->
                val evaluados = receta.ingredientes.map { req ->
                    val clave = req.nombreClave.trim().lowercase()
                    val sumaDisponible = inventario
                        .filter { item -> item.nombre.lowercase().contains(clave) }
                        .sumOf { it.cantidad }

                    IngredienteEvaluado(
                        requerido = req,
                        disponibleCantidad = sumaDisponible,
                        tieneSuficiente = sumaDisponible > 0.0 && sumaDisponible >= req.cantidadNecesaria
                    )
                }

                val coincidenciaBloqueo = restriccionesNormalizadas.firstOrNull { restriccion ->
                    receta.ingredientes.any { it.nombreClave.lowercase().contains(restriccion) } ||
                            receta.titulo.lowercase().contains(restriccion)
                }

                RecetaRecomendada(
                    receta = receta,
                    ingredientesEvaluados = evaluados,
                    coincidencias = evaluados.count { it.tieneSuficiente },
                    bloqueadaPorFamilia = coincidenciaBloqueo != null,
                    motivoBloqueo = coincidenciaBloqueo?.let { "Restricción familiar: $it" }
                )
            }
            .sortedWith(
                compareBy<RecetaRecomendada> { it.bloqueadaPorFamilia }
                    .thenByDescending { it.estaCompleta }
                    .thenByDescending { it.coincidencias }
            )
    }
}