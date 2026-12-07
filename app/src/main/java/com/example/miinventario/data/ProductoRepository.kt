package com.example.miinventario.data
class ProductoRepository(private val dao: ProductoDao) {
    val productos = dao.consultar()
    suspend fun buscar(id: Long) = dao.buscar(id)
    suspend fun guardar(producto: Producto) {
        if (producto.id == 0L) dao.crear(producto)
        else check(dao.actualizar(producto) == 1) { "El registro ya no existe" }
    }
    suspend fun eliminar(producto: Producto) {
        check(dao.eliminar(producto) == 1) { "El registro ya no existe" }
    }
}
