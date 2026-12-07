package com.example.miinventario.ui
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.miinventario.data.*
import com.example.miinventario.domain.Formulario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class InventarioViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ProductoRepository(InventarioDatabase.obtener(app).productos())
    val mensaje = MutableStateFlow<String?>(null)
    val ocupado = MutableStateFlow(false)
    val productos = repo.productos.catch {
        mensaje.value = "No se pudieron consultar los productos."
        emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    suspend fun buscar(id: Long) = repo.buscar(id)
    fun guardar(id: Long, formulario: Formulario, alExito: () -> Unit) =
        ejecutar(if (id == 0L) "Producto registrado" else "Producto actualizado", alExito) {
            repo.guardar(formulario.producto(id))
        }
    fun eliminar(producto: Producto) = ejecutar("Producto eliminado", {}) { repo.eliminar(producto) }
    private fun ejecutar(exito: String, alExito: () -> Unit, tarea: suspend () -> Unit) {
        if (ocupado.value) return
        ocupado.value = true
        viewModelScope.launch {
            try { tarea(); mensaje.value = exito; alExito() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mensaje.value = "No se pudo completar la operación. Intenta nuevamente." }
            finally { ocupado.value = false }
        }
    }
}
