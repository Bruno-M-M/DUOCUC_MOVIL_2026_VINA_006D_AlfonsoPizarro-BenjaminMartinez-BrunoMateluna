package com.fundaciontextil.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fundaciontextil.ui.theme.FundacionTextilTheme
import java.time.Instant
import kotlinx.coroutines.delay

private const val REFRESCO_CONVERSACION_MS = 5_000L

@Composable
fun ConversacionScreen(
    destino: DestinoChat,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
    mensajeInicial: String = "",
    viewModel: ConversacionViewModel = viewModel(
        key = "chat-$destino",
        factory = ConversacionViewModel.factory(destino, mensajeInicial),
    ),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(REFRESCO_CONVERSACION_MS)
                viewModel.actualizar()
            }
        }
    }
    ConversacionContenido(
        estado = estado,
        alVolver = alVolver,
        alEscribir = viewModel::cambiarBorrador,
        alEnviar = viewModel::enviar,
        alReintentarMensaje = viewModel::reintentar,
        alReintentar = viewModel::abrir,
        modifier = modifier,
    )
}

@Composable
internal fun ConversacionContenido(
    estado: ConversacionUiState,
    alVolver: () -> Unit,
    alEscribir: (String) -> Unit,
    alEnviar: () -> Unit,
    alReintentarMensaje: (String) -> Unit,
    alReintentar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = alVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(
                estado.titulo.ifBlank { "Conversación" },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HorizontalDivider()

        when {
            estado.cargando -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            estado.error != null -> Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(estado.error, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Button(onClick = alReintentar) { Text("Reintentar") }
            }
            estado.mensajes.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Escribe el primer mensaje. Tu teléfono y tu correo no se muestran.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> ListaDeMensajes(estado.mensajes, alReintentarMensaje, Modifier.weight(1f))
        }

        estado.aviso?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = estado.borrador,
                onValueChange = alEscribir,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe un mensaje") },
                maxLines = 4,
                enabled = !estado.cargando && estado.error == null,
            )
            IconButton(onClick = alEnviar, enabled = estado.puedeEnviar) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
            }
        }
    }
}

@Composable
private fun ListaDeMensajes(
    mensajes: List<MensajeEnPantalla>,
    alReintentar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val elementos = remember(mensajes) { agruparPorDia(mensajes) }
    val lista = rememberLazyListState()
    LaunchedEffect(elementos.size) {
        lista.animateScrollToItem(elementos.lastIndex)
    }
    LazyColumn(
        state = lista,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(elementos, key = { it.clave() }) { elemento ->
            when (elemento) {
                is ElementoChat.Dia -> Text(
                    elemento.titulo,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                )
                is ElementoChat.Burbuja -> Burbuja(elemento.mensaje, alReintentar)
            }
        }
    }
}

private fun ElementoChat.clave(): String = when (this) {
    is ElementoChat.Dia -> "dia-$titulo"
    is ElementoChat.Burbuja -> mensaje.clave
}

@Composable
private fun Burbuja(mensaje: MensajeEnPantalla, alReintentar: (String) -> Unit) {
    val fallido = mensaje.estado == EstadoEnvio.FALLIDO
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mensaje.propio) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (mensaje.propio) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 280.dp)
                .then(if (fallido) Modifier.clickable { alReintentar(mensaje.clave) } else Modifier),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(mensaje.texto, style = MaterialTheme.typography.bodyLarge)
                Text(
                    when (mensaje.estado) {
                        EstadoEnvio.ENVIADO -> horaDe(mensaje.hora)
                        EstadoEnvio.ENVIANDO -> "Enviando…"
                        EstadoEnvio.FALLIDO -> "No enviado · toca para reintentar"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fallido) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConversacionPreview() {
    val ahora = Instant.now()
    FundacionTextilTheme {
        ConversacionContenido(
            estado = ConversacionUiState(
                titulo = "Telar Verde",
                cargando = false,
                mensajes = listOf(
                    MensajeEnPantalla("1", 1, "Hola, ¿hacen arreglos de chaquetas?", true, ahora),
                    MensajeEnPantalla("2", 2, "¡Hola! Sí, cuéntame qué necesitas.", false, ahora),
                    MensajeEnPantalla("local-1", null, "Se le salió el cierre", true, ahora, EstadoEnvio.FALLIDO),
                ),
            ),
            alVolver = {}, alEscribir = {}, alEnviar = {}, alReintentarMensaje = {}, alReintentar = {},
        )
    }
}
