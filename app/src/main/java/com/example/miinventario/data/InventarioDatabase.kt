package com.example.miinventario.data
import android.content.Context
import androidx.room.*

@Database(entities = [Producto::class], version = 1, exportSchema = false)
abstract class InventarioDatabase : RoomDatabase() {
    abstract fun productos(): ProductoDao
    companion object {
        @Volatile private var instancia: InventarioDatabase? = null
        fun obtener(context: Context): InventarioDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext, InventarioDatabase::class.java,
                    "inventario.db"
                ).build().also { instancia = it }
            }
    }
}
