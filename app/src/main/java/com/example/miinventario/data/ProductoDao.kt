package com.example.miinventario.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {
    @Query("SELECT * FROM productos ORDER BY nombre COLLATE NOCASE, id")
    fun consultar(): Flow<List<Producto>>
    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun buscar(id: Long): Producto?
    @Insert suspend fun crear(producto: Producto): Long
    @Update suspend fun actualizar(producto: Producto): Int
    @Delete suspend fun eliminar(producto: Producto): Int
}
