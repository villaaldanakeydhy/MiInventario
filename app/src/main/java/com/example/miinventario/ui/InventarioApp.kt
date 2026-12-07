package com.example.miinventario.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.miinventario.data.Producto
import com.example.miinventario.domain.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioApp(vm: InventarioViewModel = viewModel()) {
    val nav = rememberNavController()
    val productos by vm.productos.collectAsStateWithLifecycle()
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        mensaje?.let { snackbar.showSnackbar(it); vm.mensaje.value = null }
    }
    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        NavHost(navController = nav, startDestination = "lista", modifier = Modifier.padding(padding)) {
            composable("lista") {
                PantallaLista(productos, ocupado, { nav.navigate("formulario/0") },
                    { nav.navigate("formulario/${it.id}") }, vm::eliminar)
            }
            composable("formulario/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entrada ->
                val id = entrada.arguments?.getLong("id") ?: 0L
                var inicial by remember(id) { mutableStateOf<Formulario?>(if (id == 0L) Formulario() else null) }
                var errorCarga by remember(id) { mutableStateOf(false) }
                LaunchedEffect(id) {
                    if (id != 0L) {
                        try { inicial = vm.buscar(id)?.formulario(); errorCarga = inicial == null }
                        catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (e: Exception) { errorCarga = true }
                    }
                }
                val datos = inicial
                when {
                    errorCarga -> Column(Modifier.padding(24.dp)) {
                        Text("No se pudo cargar el registro")
                        Button(onClick = { nav.popBackStack() }) { Text("Volver") }
                    }
                    datos == null -> CircularProgressIndicator(Modifier.padding(24.dp))
                    else -> PantallaFormulario(id, datos, ocupado,
                        { nav.popBackStack() }, { vm.guardar(id, it) { nav.popBackStack() } })
                }
            }
        }
    }
}

@Composable
private fun PantallaLista(productos: List<Producto>, ocupado: Boolean,
    crear: () -> Unit, editar: (Producto) -> Unit, eliminar: (Producto) -> Unit) {
    var pendiente by remember { mutableStateOf<Producto?>(null) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mi Inventario", style = MaterialTheme.typography.headlineLarge)
        Text("${productos.size} productos registrados · Almacenamiento local")
        Button(onClick = crear, enabled = !ocupado, modifier = Modifier.fillMaxWidth()) { Text("+ Nuevo producto") }
        if (productos.isEmpty()) Text("No hay productos. Registra el primero.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(productos, key = { it.id }) { producto ->
                TarjetaProducto(producto, !ocupado, { editar(producto) }, { pendiente = producto })
            }
        }
    }
    pendiente?.let { producto ->
        AlertDialog(onDismissRequest = { pendiente = null },
            title = { Text("Eliminar producto") },
            text = { Text("¿Eliminar ${producto.nombre}? Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { pendiente = null; eliminar(producto) }, enabled = !ocupado) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { pendiente = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun TarjetaProducto(producto: Producto, habilitado: Boolean, editar: () -> Unit, eliminar: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(producto.nombre, style = MaterialTheme.typography.titleLarge)
            Text("Categoría: ${producto.categoria}")
            Text("Cantidad: ${producto.cantidad}")
            Text("Precio: MXN " + java.math.BigDecimal.valueOf(producto.precioCentavos, 2).toPlainString())
            Text("ID: ${producto.id}", style = MaterialTheme.typography.bodySmall)
            Row {
                TextButton(onClick = editar, enabled = habilitado) { Text("Editar") }
                TextButton(onClick = eliminar, enabled = habilitado) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun PantallaFormulario(id: Long, inicial: Formulario, ocupado: Boolean, volver: () -> Unit, guardar: (Formulario) -> Unit) {
    var nombre by rememberSaveable(id) { mutableStateOf(inicial.nombre) }
    var categoria by rememberSaveable(id) { mutableStateOf(inicial.categoria) }
    var cantidad by rememberSaveable(id) { mutableStateOf(inicial.cantidad) }
    var precio by rememberSaveable(id) { mutableStateOf(inicial.precio) }
    var intento by rememberSaveable(id) { mutableStateOf(false) }
    val formulario = Formulario(nombre, categoria, cantidad, precio)
    val errores = if (intento) formulario.errores() else emptyMap()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (id == 0L) "Nuevo producto" else "Editar producto", style = MaterialTheme.typography.headlineMedium)
        Text("Todos los campos son obligatorios.")
        Campo("Nombre", nombre, { nombre = it }, errores["nombre"], habilitado = !ocupado)
        Campo("Categoría", categoria, { categoria = it }, errores["categoria"], habilitado = !ocupado)
        Campo("Cantidad", cantidad, { cantidad = it }, errores["cantidad"], KeyboardType.Number, !ocupado)
        Campo("Precio (MXN)", precio, { precio = it }, errores["precio"], KeyboardType.Decimal, !ocupado)
        Button(onClick = { intento = true; if (formulario.errores().isEmpty()) guardar(formulario) },
            enabled = !ocupado, modifier = Modifier.fillMaxWidth()) { Text(if (ocupado) "Guardando..." else "Guardar") }
        OutlinedButton(onClick = volver, enabled = !ocupado, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
    }
}

@Composable
private fun Campo(etiqueta: String, valor: String, cambiar: (String) -> Unit, error: String?,
    teclado: KeyboardType = KeyboardType.Text, habilitado: Boolean = true) {
    OutlinedTextField(value = valor, onValueChange = cambiar,
        modifier = Modifier.fillMaxWidth(), label = { Text(etiqueta) }, singleLine = true,
        enabled = habilitado, isError = error != null,
        supportingText = { if (error != null) Text(error) },
        keyboardOptions = KeyboardOptions(keyboardType = teclado))
}
