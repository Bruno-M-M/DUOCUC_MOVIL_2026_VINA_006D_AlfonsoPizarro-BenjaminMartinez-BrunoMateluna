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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Emprendedora
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.remote.ResultadoRemoto
import com.fundaciontextil.data.repository.ResultadoPublicacion
import com.fundaciontextil.ui.foto.FotoProducto
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CatalogoEmprendedoraScreen(
    emprendedoraId: Long,
    alEditar: (Long) -> Unit,
    alVolver: () -> Unit,
    dolarViewModel: DolarViewModel = viewModel(),
    viewModel: CatalogoEmprendedoraViewModel = viewModel(
        key = "catalogo-$emprendedoraId",
        factory = CatalogoEmprendedoraViewModel.factory(emprendedoraId),
    ),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val publicacion = ServiceLocator.publicacionRepository
    val emprendedoras by ServiceLocator.catalogoRepository.emprendedoras
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val resultadoDolar by dolarViewModel.dolar.collectAsStateWithLifecycle()
    val dolar = (resultadoDolar as? ResultadoRemoto.Exito)?.datos
    val emprendedora = emprendedoras.firstOrNull { it.id == emprendedoraId }
    val mensajeDolar = mensajeDolar(resultadoDolar)

    // Solo la dueña del catálogo o una administradora ve los botones.
    val puedeGestionar by produceState(false, emprendedoraId) {
        value = publicacion.puedeGestionar(emprendedoraId)
    }
    val alcance = rememberCoroutineScope()
    var porEliminar by remember { mutableStateOf<Producto?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    porEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar producto?") },
            text = { Text("«${producto.nombre}» se eliminará del catálogo. Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    porEliminar = null
                    alcance.launch {
                        val resultado = try {
                            publicacion.eliminar(producto.id)
                        } catch (e: Exception) {
                            null
                        }
                        mensaje = if (resultado == ResultadoPublicacion.Publicado) null
                        else "No se pudo eliminar el producto"
                    }
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } },
        )
    }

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
            item(span = { GridItemSpan(maxLineSpan) }) { Encabezado(emprendedora, mensajeDolar) }
            mensaje?.let { m ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(m, color = MaterialTheme.colorScheme.error)
                }
            }
            itemsIndexed(e.productos, key = { _, p -> p.id }) { indice, producto ->
                AparecerAlEntrar(indice) {
                    TarjetaProducto(
                        producto = producto,
                        dolar = dolar,
                        puedeGestionar = puedeGestionar,
                        alEditar = { alEditar(producto.id) },
                        alEliminar = { porEliminar = producto },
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
            Encabezado(emprendedora, mensajeDolar)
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
}

@Composable
private fun Encabezado(emprendedora: Emprendedora?, mensajeDolar: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            emprendedora?.emprendimiento ?: "Catálogo",
            style = MaterialTheme.typography.headlineSmall,
        )
        emprendedora?.let { Text("${it.nombre} · ${it.comuna}", style = MaterialTheme.typography.bodyMedium) }
        Text(mensajeDolar, style = MaterialTheme.typography.bodySmall)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = alEditar) { Text("Editar") }
                        TextButton(onClick = alEliminar) { Text("Eliminar") }
                    }
                }
            }
        }
    }
}

private fun formatoPrecio(precio: Int): String =
    "$" + NumberFormat.getIntegerInstance(Locale("es", "CL")).format(precio)