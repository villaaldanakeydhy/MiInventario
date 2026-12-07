package com.example.miinventario.domain
import com.example.miinventario.data.Producto

data class Formulario(val nombre: String = "", val categoria: String = "", val cantidad: String = "", val precio: String = "") {
    fun errores(): Map<String, String> = buildMap {
        if (nombre.isBlank() || nombre.length > 100) put("nombre", "Escribe un nombre de 1 a 100 caracteres")
        if (categoria.isBlank() || categoria.length > 100) put("categoria", "Escribe una categoría de 1 a 100 caracteres")
        if (cantidad.toIntOrNull()?.let { it >= 0 } != true) put("cantidad", "Escribe una cantidad entera no negativa")
        if (centavos() == null) put("precio", "Escribe un precio válido, con máximo dos decimales")
    }
    private fun centavos(): Long? {
        val limpio = precio.trim().replace(',', '.')
        if (!limpio.matches(Regex("[0-9]{1,9}(\\.[0-9]{1,2})?"))) return null
        return limpio.toBigDecimal().movePointRight(2).longValueExact()
    }
    fun producto(id: Long): Producto {
        require(errores().isEmpty())
        return Producto(id, nombre.trim(), categoria.trim(), cantidad.toInt(), centavos()!!)
    }
}
fun Producto.formulario() = Formulario(nombre, categoria, cantidad.toString(),
    java.math.BigDecimal.valueOf(precioCentavos, 2).toPlainString())
