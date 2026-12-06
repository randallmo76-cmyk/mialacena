package recetas

enum class MomentoComida(val etiqueta: String) {
    TODOS("Todos"),
    DESAYUNO("Desayuno"),
    ALMUERZO("Almuerzo"),
    CENA("Cena"),
    POSTRE("Postres"),
    FRESCO("Frescos")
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
    val motivoBloqueo: String? = null,
    val coincideConPreferencia: Boolean = false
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
        // ==================== DESAYUNOS ====================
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
            id = "gallo_pinto_natilla",
            titulo = "Gallo pinto con natilla y pan",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 15,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("frijol", 1.0, "paquetes"),
                IngredienteRequerido("natilla", 100.0, "gramos"),
                IngredienteRequerido("pan", 2.0, "unidades")
            ),
            pasosResumen = "Calienta el pinto, sírvelo con natilla y acompaña con pan caliente o tostado."
        ),
        RecetaPlantilla(
            id = "tostadas_fruta_leche",
            titulo = "Pan tostado con fruta y leche",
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
            id = "tortilla_huevo_queso",
            titulo = "Tortilla de huevo con queso",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("huevo", 2.0, "unidades"),
                IngredienteRequerido("queso", 80.0, "gramos")
            ),
            pasosResumen = "Bate los huevos con una pizca de sal, vierte en sartén caliente y agrega el queso antes de doblar."
        ),
        RecetaPlantilla(
            id = "avena_cocida_canela",
            titulo = "Avena caliente con leche",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 12,
            ingredientes = listOf(
                IngredienteRequerido("avena", 100.0, "gramos"),
                IngredienteRequerido("leche", 0.5, "litros")
            ),
            pasosResumen = "Cocina la avena con leche a fuego medio removiendo hasta que espese y endulza a tu gusto."
        ),
        RecetaPlantilla(
            id = "panqueques_caseros",
            titulo = "Panqueques rápidos de desayuno",
            momento = MomentoComida.DESAYUNO,
            tiempoMinutos = 18,
            ingredientes = listOf(
                IngredienteRequerido("harina", 150.0, "gramos"),
                IngredienteRequerido("huevo", 1.0, "unidades"),
                IngredienteRequerido("leche", 0.25, "litros")
            ),
            pasosResumen = "Mezcla harina, huevo y leche hasta lograr una masa fluida y cocina por ambos lados en sartén."
        ),

        // ==================== ALMUERZOS ====================
        RecetaPlantilla(
            id = "casado_rapido",
            titulo = "Casado con arroz, pollo y ensalada",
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
            id = "arroz_con_pollo_verduras",
            titulo = "Arroz con pollo y vegetales",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 30,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("pollo", 250.0, "gramos"),
                IngredienteRequerido("zanahoria", 1.0, "unidades")
            ),
            pasosResumen = "Sofríe el pollo en trozos con zanahoria picada y especias, agrega el arroz y cocina hasta secar."
        ),
        RecetaPlantilla(
            id = "arroz_con_atun",
            titulo = "Arroz con atún y vegetales",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 15,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("atun", 1.0, "unidades"),
                IngredienteRequerido("cebolla", 1.0, "unidades")
            ),
            pasosResumen = "Mezcla el arroz cocido con el atún escurrido, cebolla picada y condimentos al gusto."
        ),
        RecetaPlantilla(
            id = "pasta_salsa_casera",
            titulo = "Pasta con salsa de tomate y ajo",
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
            id = "pasta_con_atun",
            titulo = "Pasta cremosa con atún",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 18,
            ingredientes = listOf(
                IngredienteRequerido("pasta", 250.0, "gramos"),
                IngredienteRequerido("atun", 1.0, "unidades"),
                IngredienteRequerido("tomate", 1.0, "unidades")
            ),
            pasosResumen = "Cocina la pasta, escurre y revuelve con el atún, tomate picado y un toque de aceite o especias."
        ),
        RecetaPlantilla(
            id = "picadillo_papa_carne",
            titulo = "Picadillo de papa con carne o res",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 30,
            ingredientes = listOf(
                IngredienteRequerido("papa", 3.0, "unidades"),
                IngredienteRequerido("carne", 250.0, "gramos"),
                IngredienteRequerido("culantro", 1.0, "unidades")
            ),
            pasosResumen = "Pica la papa en cuadritos, sofríe con la carne molida o picada y condimenta con culantro y especias."
        ),
        RecetaPlantilla(
            id = "lentejas_guisadas_arroz",
            titulo = "Lentejas guisadas con arroz",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 35,
            ingredientes = listOf(
                IngredienteRequerido("lenteja", 200.0, "gramos"),
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("zanahoria", 1.0, "unidades")
            ),
            pasosResumen = "Cocina las lentejas con zanahoria y condimentos hasta suavizar y sírvelas junto al arroz."
        ),
        RecetaPlantilla(
            id = "frijoles_con_arroz_y_carne",
            titulo = "Frijoles guisados con arroz y proteína",
            momento = MomentoComida.ALMUERZO,
            tiempoMinutos = 25,
            ingredientes = listOf(
                IngredienteRequerido("frijol", 1.0, "paquetes"),
                IngredienteRequerido("arroz", 1.0, "paquetes"),
                IngredienteRequerido("pollo", 200.0, "gramos")
            ),
            pasosResumen = "Prepara los frijoles bien condimentados, acompáñalos con arroz y la porción de pollo cocinado."
        ),

        // ==================== CENAS ====================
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
            id = "crema_o_pure_de_papa",
            titulo = "Puré de papa suave con queso",
            momento = MomentoComida.CENA,
            tiempoMinutos = 20,
            ingredientes = listOf(
                IngredienteRequerido("papa", 3.0, "unidades"),
                IngredienteRequerido("leche", 0.2, "litros"),
                IngredienteRequerido("queso", 80.0, "gramos")
            ),
            pasosResumen = "Hierve las papas, haz puré con un chorrito de leche y mezcla con queso rallado o en trozos."
        ),
        RecetaPlantilla(
            id = "sandwich_o_quesadilla",
            titulo = "Sándwich o quesadilla con queso",
            momento = MomentoComida.CENA,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("pan", 2.0, "unidades"),
                IngredienteRequerido("queso", 100.0, "gramos")
            ),
            pasosResumen = "Arma el sándwich con el queso disponible y dóralo en sartén a fuego suave hasta que derrita."
        ),
        RecetaPlantilla(
            id = "ensalada_fresca_atun",
            titulo = "Ensalada fresca con atún y tomate",
            momento = MomentoComida.CENA,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("atun", 1.0, "unidades"),
                IngredienteRequerido("tomate", 2.0, "unidades"),
                IngredienteRequerido("lechuga", 1.0, "unidades")
            ),
            pasosResumen = "Lava y trocea la lechuga y el tomate, agrega el atún y aliña con limón, sal o aceite."
        ),
        RecetaPlantilla(
            id = "caldo_de_pollo_rapido",
            titulo = "Caldo ligero de pollo con papa",
            momento = MomentoComida.CENA,
            tiempoMinutos = 25,
            ingredientes = listOf(
                IngredienteRequerido("pollo", 150.0, "gramos"),
                IngredienteRequerido("papa", 2.0, "unidades"),
                IngredienteRequerido("culantro", 1.0, "unidades")
            ),
            pasosResumen = "Cocina trozos de pollo y papa en agua con sal y especias suaves, y termina con culantro picado."
        ),
        RecetaPlantilla(
            id = "tostadas_con_huevo_duro",
            titulo = "Pan con huevo revuelto o duro y tomate",
            momento = MomentoComida.CENA,
            tiempoMinutos = 12,
            ingredientes = listOf(
                IngredienteRequerido("pan", 2.0, "unidades"),
                IngredienteRequerido("huevo", 2.0, "unidades"),
                IngredienteRequerido("tomate", 1.0, "unidades")
            ),
            pasosResumen = "Prepara los huevos al gusto, acompáñalos con rodajas de tomate fresco y pan."
        ),

        // ==================== POSTRES ====================
        RecetaPlantilla(
            id = "arroz_con_leche_casero",
            titulo = "Arroz con leche y canela",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 30,
            ingredientes = listOf(
                IngredienteRequerido("arroz", 0.5, "paquetes"),
                IngredienteRequerido("leche", 0.75, "litros"),
                IngredienteRequerido("azucar", 100.0, "gramos")
            ),
            pasosResumen = "Cocina el arroz con agua y canela o vainilla si tienes, agrega la leche y el azúcar y remueve hasta espesar."
        ),
        RecetaPlantilla(
            id = "banano_con_leche_y_azucar",
            titulo = "Postre rápido de banano, leche y canela",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 8,
            ingredientes = listOf(
                IngredienteRequerido("banano", 2.0, "unidades"),
                IngredienteRequerido("leche", 0.25, "litros"),
                IngredienteRequerido("azucar", 40.0, "gramos")
            ),
            pasosResumen = "Corta los bananos en rodajas, sírvelos con leche y un toque de azúcar o canela al gusto."
        ),
        RecetaPlantilla(
            id = "ensalada_de_frutas_dulce",
            titulo = "Ensalada de frutas frescas",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("banano", 1.0, "unidades"),
                IngredienteRequerido("papaya", 1.0, "unidades"),
                IngredienteRequerido("pina", 1.0, "unidades")
            ),
            pasosResumen = "Pica las frutas disponibles en trozos parejos, mézclalas en un tazón y sírvelas bien frías."
        ),
        RecetaPlantilla(
            id = "tostadas_dulces_o_francesas",
            titulo = "Pan dulce con huevo, leche y azúcar",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 12,
            ingredientes = listOf(
                IngredienteRequerido("pan", 2.0, "unidades"),
                IngredienteRequerido("huevo", 1.0, "unidades"),
                IngredienteRequerido("leche", 0.2, "litros")
            ),
            pasosResumen = "Bate el huevo con la leche y un poco de azúcar o canela, pasa el pan y dóralo en sartén."
        ),
        RecetaPlantilla(
            id = "galletas_o_bolitas_avena_banano",
            titulo = "Bolitas dulces de avena y banano",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 15,
            ingredientes = listOf(
                IngredienteRequerido("avena", 120.0, "gramos"),
                IngredienteRequerido("banano", 2.0, "unidades")
            ),
            pasosResumen = "Machaca los bananos maduros, mézclalos con la avena (y azúcar o canela si deseas) y forma porciones."
        ),
        RecetaPlantilla(
            id = "manzana_o_fruta_salteada_dulce",
            titulo = "Fruta salteada con azúcar y canela",
            momento = MomentoComida.POSTRE,
            tiempoMinutos = 10,
            ingredientes = listOf(
                IngredienteRequerido("manzana", 2.0, "unidades"),
                IngredienteRequerido("azucar", 40.0, "gramos")
            ),
            pasosResumen = "Corta la fruta en láminas y saltéala a fuego suave con azúcar o mantequilla hasta ablandar."
        ),

        // ==================== FRESCOS ====================
        RecetaPlantilla(
            id = "fresco_de_pina_natural",
            titulo = "Fresco natural de piña",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("pina", 1.0, "unidades"),
                IngredienteRequerido("azucar", 50.0, "gramos")
            ),
            pasosResumen = "Licúa la piña en trozos con agua fría y azúcar al gusto, cuela si prefieres y sirve con hielo."
        ),
        RecetaPlantilla(
            id = "fresco_de_papaya_y_leche",
            titulo = "Fresco o batido de papaya",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("papaya", 1.0, "unidades"),
                IngredienteRequerido("leche", 0.3, "litros")
            ),
            pasosResumen = "Licúa la papaya con leche o agua fría y endulza a tu gusto para un fresco espeso y refrescante."
        ),
        RecetaPlantilla(
            id = "batido_banano_leche",
            titulo = "Batido de banano con leche",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("banano", 2.0, "unidades"),
                IngredienteRequerido("leche", 0.5, "litros")
            ),
            pasosResumen = "Licúa el banano con la leche fría y azúcar o avena al gusto hasta obtener una mezcla cremosa."
        ),
        RecetaPlantilla(
            id = "limonada_o_fresco_citrico",
            titulo = "Fresco cítrico de limón o naranja",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("limon", 3.0, "unidades"),
                IngredienteRequerido("azucar", 60.0, "gramos")
            ),
            pasosResumen = "Exprime el jugo cítrico, mezcla con agua fría y azúcar al gusto y revuelve bien."
        ),
        RecetaPlantilla(
            id = "fresco_de_mango_o_fresa",
            titulo = "Fresco natural de mango o fresa",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("mango", 2.0, "unidades"),
                IngredienteRequerido("azucar", 50.0, "gramos")
            ),
            pasosResumen = "Licúa la fruta con agua bien fría y azúcar al gusto hasta lograr un fresco homogéneo."
        ),
        RecetaPlantilla(
            id = "fresco_de_sandia",
            titulo = "Fresco refrescante de sandía",
            momento = MomentoComida.FRESCO,
            tiempoMinutos = 5,
            ingredientes = listOf(
                IngredienteRequerido("sandia", 1.0, "unidades"),
                IngredienteRequerido("azucar", 30.0, "gramos")
            ),
            pasosResumen = "Licúa trozos de sandía sin semillas con un poco de agua fría y azúcar suave al gusto."
        )
    )

    private fun normalizarTexto(texto: String): String {
        return texto
            .trim()
            .lowercase()
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
    }

    private fun coincideIngrediente(nombreInventario: String, claveIngrediente: String): Boolean {
        val inv = normalizarTexto(nombreInventario)
        val clave = normalizarTexto(claveIngrediente)
        if (inv.contains(clave)) return true

        val sinonimos = mapOf(
            "frijol" to listOf("frijoles", "frijol"),
            "huevo" to listOf("huevos", "huevo"),
            "banano" to listOf("platano", "platanos", "bananos", "guineo"),
            "atun" to listOf("atun"),
            "papa" to listOf("papas", "papa"),
            "tomate" to listOf("tomates", "tomate"),
            "cebolla" to listOf("cebollas", "cebolla"),
            "zanahoria" to listOf("zanahorias", "zanahoria"),
            "pan" to listOf("panes", "pan"),
            "queso" to listOf("quesos", "queso"),
            "pollo" to listOf("pechuga", "muslo", "pollo"),
            "carne" to listOf("res", "cerdo", "molida", "carne"),
            "lenteja" to listOf("lentejas", "lenteja"),
            "culantro" to listOf("cilantro", "culantro"),
            "pina" to listOf("pinas", "pina"),
            "papaya" to listOf("papayas", "papaya"),
            "limon" to listOf("limones", "limon"),
            "naranja" to listOf("naranjas", "naranja"),
            "mango" to listOf("mangos", "mango"),
            "fresa" to listOf("fresas", "fresa"),
            "manzana" to listOf("manzanas", "manzana"),
            "sandia" to listOf("sandias", "sandia"),
            "azucar" to listOf("azucares", "azucar", "dulce")
        )

        val variantes = sinonimos[clave].orEmpty()
        return variantes.any { inv.contains(it) }
    }

    fun recomendar(
        inventario: List<ViverDisponible>,
        momentoSeleccionado: MomentoComida,
        restriccionesFamilia: List<String> = emptyList(),
        preferenciasFamilia: List<String> = emptyList()
    ): List<RecetaRecomendada> {
        val restriccionesNormalizadas = restriccionesFamilia
            .map { normalizarTexto(it) }
            .filter { it.isNotBlank() }

        val preferenciasNormalizadas = preferenciasFamilia
            .map { normalizarTexto(it) }
            .filter { it.isNotBlank() }

        return catalogoBase
            .filter { receta ->
                momentoSeleccionado == MomentoComida.TODOS || receta.momento == momentoSeleccionado
            }
            .map { receta ->
                val evaluados = receta.ingredientes.map { req ->
                    val sumaDisponible = inventario
                        .filter { item -> coincideIngrediente(item.nombre, req.nombreClave) }
                        .sumOf { it.cantidad }

                    IngredienteEvaluado(
                        requerido = req,
                        disponibleCantidad = sumaDisponible,
                        tieneSuficiente = sumaDisponible > 0.0 && sumaDisponible >= req.cantidadNecesaria
                    )
                }

                val coincidenciaBloqueo = restriccionesNormalizadas.firstOrNull { restriccion ->
                    receta.ingredientes.any {
                        normalizarTexto(it.nombreClave).contains(restriccion) ||
                                coincideIngrediente(it.nombreClave, restriccion)
                    } || normalizarTexto(receta.titulo).contains(restriccion)
                }

                val esPreferida = preferenciasNormalizadas.any { pref ->
                    receta.ingredientes.any {
                        normalizarTexto(it.nombreClave).contains(pref) ||
                                coincideIngrediente(it.nombreClave, pref)
                    } ||
                            normalizarTexto(receta.titulo).contains(pref) ||
                            normalizarTexto(receta.momento.etiqueta).contains(pref)
                }

                RecetaRecomendada(
                    receta = receta,
                    ingredientesEvaluados = evaluados,
                    coincidencias = evaluados.count { it.tieneSuficiente },
                    bloqueadaPorFamilia = coincidenciaBloqueo != null,
                    motivoBloqueo = coincidenciaBloqueo?.let { "Restricción familiar: $it" },
                    coincideConPreferencia = esPreferida
                )
            }
            .sortedWith(
                compareBy<RecetaRecomendada> { it.bloqueadaPorFamilia }
                    .thenByDescending { it.estaCompleta }
                    .thenByDescending { !it.bloqueadaPorFamilia && it.coincideConPreferencia }
                    .thenByDescending { it.coincidencias }
            )
    }
}