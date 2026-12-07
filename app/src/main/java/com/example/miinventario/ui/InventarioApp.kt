package com.example.miinventario.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF2457D6),
        onPrimary = Color.White,
        secondary = Color(0xFF4F648C),
        background = Color(0xFFF1F5FB),
        surface = Color.White,
        onSurface = Color(0xFF17233E),
        onBackground = Color(0xFF17233E),
        surfaceVariant = Color(0xFFE8EDF7),
        onSurfaceVariant = Color(0xFF52617B),
        error = Color(0xFFB32640)
    )) { InventarioContenido(vm) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventarioContenido(vm: InventarioViewModel) {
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
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(Color(0xFF152B63), Color(0xFF376CE8))),
                    RoundedCornerShape(28.dp)
                ).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("CONTROL DE STOCK", color = Color(0xFFD1DEFF), style = MaterialTheme.typography.labelMedium)
                Text("Mi Inventario", color = Color.White, style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold)
                Text("Tus productos, siempre contigo.", color = Color(0xFFE0E9FF))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Indicador("Productos", productos.size.toString(), Modifier.weight(1f))
                    Indicador("Unidades", productos.sumOf { it.cantidad.toLong() }.toString(), Modifier.weight(1f))
                }
                Text("• Almacenamiento local", color = Color(0xFFE0E9FF), style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            Button(onClick = crear, enabled = !ocupado,
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) {
                Text("+  Nuevo producto", fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Text("Productos registrados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (productos.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tu inventario está vacío", fontWeight = FontWeight.Bold)
                    Text("Registra tu primer producto para comenzar.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        items(productos, key = { it.id }) { producto ->
            TarjetaProducto(producto, !ocupado, { editar(producto) }, { pendiente = producto })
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
private fun Indicador(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text(valor, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(etiqueta, color = Color(0xFFE0E9FF), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun TarjetaProducto(producto: Producto, habilitado: Boolean, editar: () -> Unit, eliminar: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).background(Color(0xFFE7EEFF), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center) {
                    Text(producto.nombre.take(1).uppercase(), color = Color(0xFF2457D6),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text(producto.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(producto.categoria, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("#${producto.id}", style = MaterialTheme.typography.labelSmall)
            }
            HorizontalDivider(color = Color(0xFFE8EDF7))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Existencias", style = MaterialTheme.typography.labelMedium)
                    Text("${producto.cantidad} unidades", fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text("Precio unitario", style = MaterialTheme.typography.labelMedium)
                    Text("MXN " + java.math.BigDecimal.valueOf(producto.precioCentavos, 2).toPlainString(),
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = editar, enabled = habilitado, modifier = Modifier.weight(1f)) { Text("Editar") }
                OutlinedButton(onClick = eliminar, enabled = habilitado, modifier = Modifier.weight(1f)) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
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
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = volver, enabled = !ocupado) { Text("‹  Volver al inventario") }
        Column(Modifier.fillMaxWidth().background(Color(0xFF152B63), RoundedCornerShape(24.dp)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("INVENTARIO / REGISTRO", color = Color(0xFFD1DEFF), style = MaterialTheme.typography.labelMedium)
            Text(if (id == 0L) "Nuevo producto" else "Editar producto", color = Color.White,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Todos los campos son obligatorios.", color = Color(0xFFE0E9FF))
        }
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
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), label = { Text(etiqueta) }, singleLine = true,
        enabled = habilitado, isError = error != null,
        supportingText = if (error != null) { { Text(error) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = teclado))
}
