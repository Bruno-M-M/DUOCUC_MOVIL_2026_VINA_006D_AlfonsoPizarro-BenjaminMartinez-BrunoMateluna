package com.fundaciontextil.ui.producto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fundaciontextil.data.model.TipoProducto
import com.fundaciontextil.data.model.ValidacionesProducto
import com.fundaciontextil.data.remote.MensajesProducto
import com.fundaciontextil.ui.components.Campo
import com.fundaciontextil.ui.components.SelectorDeLista
import com.fundaciontextil.ui.components.TipoCampo
import com.fundaciontextil.ui.foto.SelectorFoto
import kotlinx.coroutines.delay

@Composable
fun NuevoProductoScreen(
    alPublicado: () -> Unit,
    alVolver: () -> Unit,
    productoId: Long? = null,
    viewModel: NuevoProductoViewModel = viewModel(factory = NuevoProductoViewModel.Factory),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(productoId) { viewModel.cargar(productoId) }
    LaunchedEffect(estado.publicado) { if (estado.publicado) alPublicado() }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (productoId != null) "Editar producto" else "Agregar producto",
            style = MaterialTheme.typography.headlineSmall,
        )

        when {
            estado.cargando -> Unit
            !estado.puedePublicar -> {
                Text(
                    if (estado.cuentaPendiente) MensajesProducto.CUENTA_PENDIENTE
                    else "No tienes permiso para esta acción.",
                )
                OutlinedButton(onClick = alVolver) { Text("Volver") }
            }
            else -> {
                if (estado.esAdmin && !estado.esEdicion) {
                    Text("Emprendedora", style = MaterialTheme.typography.titleMedium)
                    estado.emprendedoras.forEach { e ->
                        Row(
                            modifier = Modifier.fillMaxWidth().selectable(
                                selected = estado.emprendedoraId == e.id,
                                onClick = { viewModel.alElegirEmprendedora(e.id) },
                                role = Role.RadioButton,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = estado.emprendedoraId == e.id, onClick = null)
                            Text("${e.nombre} · ${e.emprendimiento}", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    estado.errorEmprendedora?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }

                SelectorDeLista(
                    etiqueta = "Tipo de producto",
                    seleccion = estado.tipo?.etiqueta,
                    opciones = TipoProducto.entries.map { it.etiqueta },
                    alElegir = { etiqueta -> TipoProducto.deEtiqueta(etiqueta)?.let(viewModel::alElegirTipo) },
                    error = estado.errorTipo,
                )

                Campo(
                    valor = estado.nombre,
                    alCambiar = viewModel::alCambiarNombre,
                    etiqueta = "Nombre del producto",
                    error = estado.errorNombre,
                    esValido = ValidacionesProducto.nombre(estado.nombre) == null,
                )

                Campo(
                    valor = estado.descripcion,
                    alCambiar = viewModel::alCambiarDescripcion,
                    etiqueta = "Descripción",
                    lineas = 3,
                    error = estado.errorDescripcion,
                    esValido = ValidacionesProducto.descripcion(estado.descripcion) == null,
                )

                Campo(
                    valor = estado.precio,
                    alCambiar = viewModel::alCambiarPrecio,
                    etiqueta = "Precio (CLP)",
                    tipo = TipoCampo.NUMERO,
                    error = estado.errorPrecio,
                    esValido = ValidacionesProducto.precio(estado.precio) == null,
                )

                Text(
                    if (estado.esEdicion) "Foto (opcional, reemplaza la actual)" else "Foto (opcional)",
                    style = MaterialTheme.typography.titleMedium,
                )
                SelectorFoto(control = viewModel.foto)

                Button(
                    enabled = estado.puedeEnviar,
                    onClick = viewModel::publicar,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            estado.guardando -> "Guardando..."
                            estado.esEdicion -> "Guardar cambios"
                            else -> "Publicar producto"
                        },
                    )
                }

                estado.mensaje?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                    LaunchedEffect(it) {
                        delay(3_000)
                        viewModel.mensajeMostrado()
                    }
                }
            }
        }
    }
}