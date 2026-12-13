package com.fundaciontextil.ui.producto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.Icons
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Emprendedora
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.remote.ResultadoRemoto
import com.fundaciontextil.ui.foto.FotoProducto
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CatalogoEmprendedoraScreen(
    emprendedoraId: Long,
    alEditar: (Long) -> Unit,
    alVolver: () -> Unit,
    alEnviarMensaje: (() -> Unit)? = null,
    dolarViewModel: DolarViewModel = viewModel(),
    viewModel: CatalogoEmprendedoraViewModel = viewModel(
        key = "catalogo-$emprendedoraId",
        factory = CatalogoEmprendedoraViewModel.factory(emprendedoraId),
    ),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val puedeGestionar by viewModel.puedeGestionar.collectAsStateWithLifecycle()
    val edicion by viewModel.edicion.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    // Solo se guarda el id (cabe en el estado guardado); el producto se busca en la lista actual.
    var editandoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var eliminandoId by rememberSaveable { mutableStateOf<Long?>(null) }
    val productos = (estado as? CatalogoUiState.ConProductos)?.productos.orEmpty()
    val emprendedoras by ServiceLocator.catalogoRepository.emprendedoras
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val resultadoDolar by dolarViewModel.dolar.collectAsStateWithLifecycle()
    val dolar = (resultadoDolar as? ResultadoRemoto.Exito)?.datos
    val emprendedora = emprendedoras.firstOrNull { it.id == emprendedoraId }
    val mensajeDolar = mensajeDolar(resultadoDolar)

    when (val e = estado) {
        is CatalogoUiState.ConProductos -> LazyVerticalGrid(
            // Adaptive: 1-2 columnas en teléfono vertical, más en horizontal o tablet.
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Encabezado y botón dentro de la grilla: en horizontal se desplazan con los productos.
            item(span = { GridItemSpan(maxLineSpan) }) { Encabezado(emprendedora, mensajeDolar, alEnviarMensaje.takeUnless { puedeGestionar }) }
            mensaje?.let { texto ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(texto, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = viewModel::mensajeMostrado) { Text("Entendido") }
                    }
                }
            }
            itemsIndexed(e.productos, key = { _, p -> p.id }) { indice, producto ->
                AparecerAlEntrar(indice) {
                    TarjetaProducto(
                        producto = producto,
                        dolar = dolar,
                        puedeGestionar = puedeGestionar,
                        alEditar = { editandoId = producto.id },
                        alEliminar = { eliminandoId = producto.id },
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedButton(onClick = alVolver) { Text("Volver") }
            }
        }

        else -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Encabezado(emprendedora, mensajeDolar, alEnviarMensaje.takeUnless { puedeGestionar })
            when (e) {
                CatalogoUiState.Cargando -> CircularProgressIndicator()
                CatalogoUiState.Vacio -> Text("Esta emprendedora aún no tiene productos.")
                is CatalogoUiState.Error -> {
                    Text(e.mensaje, color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::cargar) { Text("Reintentar") }
                }
                is CatalogoUiState.ConProductos -> Unit
            }
            mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedButton(onClick = alVolver) { Text("Volver") }
        }
    }

    productos.firstOrNull { it.id == editandoId }?.let { producto ->
        DialogoEditar(
            producto = producto,
            estado = edicion,
            alGuardar = { nombre, descripcion, precio -> viewModel.editar(producto, nombre, descripcion, precio) },
            alCerrar = {
                editandoId = null
                viewModel.edicionCerrada()
            },
        )
    }
    // Si la edición terminó bien, el cuadro se cierra solo.
    LaunchedEffect(edicion.terminada) {
        if (edicion.terminada) {
            editandoId = null
            viewModel.edicionCerrada()
        }
    }

    productos.firstOrNull { it.id == eliminandoId }?.let { producto ->
        AlertDialog(
            onDismissRequest = { eliminandoId = null },
            title = { Text("Eliminar producto") },
            text = { Text("¿Eliminar «${producto.nombre}»? No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(producto)
                    eliminandoId = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { eliminandoId = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun DialogoEditar(
    producto: Producto,
    estado: EdicionUiState,
    alGuardar: (String, String, String) -> Unit,
    alCerrar: () -> Unit,
) {
    var nombre by rememberSaveable(producto.id) { mutableStateOf(producto.nombre) }
    var descripcion by rememberSaveable(producto.id) { mutableStateOf(producto.descripcion) }
    var precio by rememberSaveable(producto.id) { mutableStateOf(producto.precio.toString()) }
    AlertDialog(
        onDismissRequest = { if (!estado.guardando) alCerrar() },
        title = { Text("Editar producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Descripción") }, minLines = 2)
                OutlinedTextField(
                    precio,
                    { precio = it.filter(Char::isDigit) },
                    label = { Text("Precio (CLP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !estado.guardando, onClick = { alGuardar(nombre, descripcion, precio) }) {
                Text(if (estado.guardando) "Guardando..." else "Guardar")
            }
        },
        dismissButton = { TextButton(enabled = !estado.guardando, onClick = alCerrar) { Text("Cancelar") } },
    )
}

@Composable
private fun Encabezado(emprendedora: Emprendedora?, mensajeDolar: String, alEnviarMensaje: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            emprendedora?.emprendimiento ?: "Catálogo",
            style = MaterialTheme.typography.headlineSmall,
        )
        emprendedora?.let { Text("${it.nombre} · ${it.comuna}", style = MaterialTheme.typography.bodyMedium) }
        Text(mensajeDolar, style = MaterialTheme.typography.bodySmall)
        alEnviarMensaje?.let { accion ->
            OutlinedButton(onClick = accion) {
                Icon(Icons.Default.Email, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enviar mensaje")
            }
        }
    }
}

@Composable
private fun AparecerAlEntrar(indice: Int, contenido: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val retraso = (indice % 6) * 60
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(300, delayMillis = retraso)) +
                scaleIn(tween(300, delayMillis = retraso), initialScale = 0.92f),
    ) { contenido() }
}

@Composable
private fun TarjetaProducto(
    producto: Producto,
    dolar: Double?,
    puedeGestionar: Boolean,
    alEditar: () -> Unit,
    alEliminar: () -> Unit,
) {
    var abierto by rememberSaveable(producto.id) { mutableStateOf(false) }
    Card(onClick = { abierto = !abierto }, modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Column {
            FotoProducto(
                nombreArchivo = producto.fotoArchivo,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            )
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                Text(producto.tipo.etiqueta, style = MaterialTheme.typography.labelMedium)
                Text(
                    producto.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = if (abierto) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(formatoPrecio(producto.precio), style = MaterialTheme.typography.titleSmall)
                dolar?.let { Text(precioEnDolares(producto.precio, it), style = MaterialTheme.typography.bodySmall) }
                if (puedeGestionar) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = alEditar) { Text("Editar") }
                        TextButton(onClick = alEliminar) { Text("Eliminar") }
                    }
                }
            }
        }
    }
}

private fun formatoPrecio(precio: Int): String =
    "$" + NumberFormat.getIntegerInstance(Locale("es", "CL")).format(precio)