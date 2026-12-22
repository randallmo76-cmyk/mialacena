package data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AlacenaDao {

    @Query("SELECT * FROM inventario ORDER BY nombre ASC")
    fun getAllProductos(): Flow<List<ProductoInventario>>

    @Query("SELECT COUNT(*) FROM inventario")
    suspend fun countProductos(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducto(producto: ProductoInventario)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductos(productos: List<ProductoInventario>)

    @Update
    suspend fun updateProducto(producto: ProductoInventario)

    @Delete
    suspend fun deleteProducto(producto: ProductoInventario)

    @Query("SELECT * FROM familia ORDER BY nombre ASC")
    fun getAllFamilia(): Flow<List<MiembroFamilia>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiembroFamilia(miembro: MiembroFamilia)

    @Update
    suspend fun updateMiembroFamilia(miembro: MiembroFamilia)

    @Delete
    suspend fun deleteMiembroFamilia(miembro: MiembroFamilia)

    @Query("SELECT * FROM historial_compras ORDER BY fecha DESC")
    fun getHistorialCompras(): Flow<List<CompraHistorial>>

    @Insert
    suspend fun insertCompraHistorial(compra: CompraHistorial)

    @Query("SELECT * FROM historial_comidas ORDER BY fecha DESC")
    fun getHistorialComidas(): Flow<List<ComidaHistorial>>

    @Insert
    suspend fun insertComidaHistorial(comida: ComidaHistorial)
}