package data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventario")
data class ProductoInventario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val categoria: String, // "Diario", "Frutas y Verduras", "Especias", "Frescos"
    val cantidad: Double,
    val unidad: String, // "unidades", "gramos", "litros", "paquetes"
    val umbralMinimo: Double = 1.0,
    val fechaActualizacion: Long = System.currentTimeMillis()
)

@Entity(tableName = "familia")
data class MiembroFamilia(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val ingredientesRechazados: String = "", // Ej: "leche, atún"
    val alergias: String = "",
    val preferencias: String = ""
)

@Entity(tableName = "historial_compras")
data class CompraHistorial(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fecha: Long = System.currentTimeMillis(),
    val tienda: String = "",
    val total: Double = 0.0,
    val detalleProductos: String
)

@Entity(tableName = "historial_comidas")
data class ComidaHistorial(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fecha: Long = System.currentTimeMillis(),
    val nombreReceta: String,
    val tipoComida: String, // "Desayuno", "Almuerzo", "Cena"
    val ingredientesUsados: String,
    val gustoFamilia: Boolean = true
)