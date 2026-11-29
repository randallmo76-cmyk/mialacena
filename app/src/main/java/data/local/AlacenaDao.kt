package data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlacenaDao {

    // --- INVENTARIO ---
    @Query("SELECT * FROM inventario ORDER BY nombre ASC")
    fun obtenerTodoInventario(): Flow<List<ProductoInventario>>

    @Query("SELECT * FROM inventario WHERE categoria = :categoria ORDER BY nombre ASC")
    fun obtenerPorCategoria(categoria: String): Flow<List<ProductoInventario>>

    @Query("SELECT * FROM inventario WHERE cantidad <= umbralMinimo ORDER BY nombre ASC")
    fun obtenerProductosPorAgotarse(): Flow<List<ProductoInventario>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProducto(producto: ProductoInventario)

    @Update
    suspend fun actualizarProducto(producto: ProductoInventario)

    @Delete
    suspend fun eliminarProducto(producto: ProductoInventario)

    // --- FAMILIA ---
    @Query("SELECT * FROM familia ORDER BY nombre ASC")
    fun obtenerFamilia(): Flow<List<MiembroFamilia>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMiembro(miembro: MiembroFamilia)

    @Update
    suspend fun actualizarMiembro(miembro: MiembroFamilia)

    @Delete
    suspend fun eliminarMiembro(miembro: MiembroFamilia)

    // --- HISTORIAL DE COMPRAS ---
    @Query("SELECT * FROM historial_compras ORDER BY fecha DESC")
    fun obtenerHistorialCompras(): Flow<List<CompraHistorial>>

    @Insert
    suspend fun registrarCompra(compra: CompraHistorial)

    // --- HISTORIAL DE COMIDAS ---
    @Query("SELECT * FROM historial_comidas ORDER BY fecha DESC")
    fun obtenerHistorialComidas(): Flow<List<ComidaHistorial>>

    @Insert
    suspend fun registrarComida(comida: ComidaHistorial)
}