package data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AlacenaDao {

    @Query("SELECT * FROM inventario ORDER BY nombre ASC")
    fun getAllProductos(): Flow<List<ProductoInventario>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducto(producto: ProductoInventario)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductos(productos: List<ProductoInventario>)

    @Update
    suspend fun updateProducto(producto: ProductoInventario)

    @Delete
    suspend fun deleteProducto(producto: ProductoInventario)
}