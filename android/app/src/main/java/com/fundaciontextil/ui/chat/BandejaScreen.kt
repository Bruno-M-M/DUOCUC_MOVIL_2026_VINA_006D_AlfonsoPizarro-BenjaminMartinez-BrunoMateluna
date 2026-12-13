package com.fundaciontextil.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fundaciontextil.data.model.Conversacion
import com.fundaciontextil.ui.theme.FundacionTextilTheme
import java.time.Instant
import kotlinx.coroutines.delay

private const val REFRESCO_BANDEJA_MS = 15_000L

@Composable
fun BandejaScreen(
    alAbrir: (Conversacion) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BandejaViewModel = viewModel(factory = BandejaViewModel.Factory),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.cargar()
                delay(REFRESCO_BANDEJA_MS)
            }
        }
    }
    BandejaContenido(estado, alAbrir, viewModel::reintentar, modifier)
}

@Composable
internal fun BandejaContenido(
    estado: BandejaUiState,
    alAbrir: (Conversacion) -> Unit,
    alReintentar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text("Mensajes", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        when (estado) {
            BandejaUiState.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            BandejaUiState.Vacia -> Text(
                "Aún no tienes mensajes. Entra al catálogo de una emprendedora y toca «Enviar mensaje».",
                style = MaterialTheme.typography.bodyLarge,
            )
            is BandejaUiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(estado.mensaje, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = alReintentar) { Text("Reintentar") }
            }
            is BandejaUiState.ConConversaciones -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(estado.conversaciones, key = { it.id }) { conversacion ->
                    FilaConversacion(conversacion, alTocar = { alAbrir(conversacion) })
                }
            }
        }
    }
}

@Composable
private fun FilaConversacion(conversacion: Conversacion, alTocar: () -> Unit) {
    val sinLeer = conversacion.noLeidos > 0
    Card(onClick = alTocar, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    conversacion.contraparte,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (sinLeer) FontWeight.Bold else FontWeight.Normal,
                )
                Text(
                    conversacion.ultimoMensaje ?: "Aún no hay mensajes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(cuandoFue(conversacion.actualizadaEn), style = MaterialTheme.typography.labelSmall)
                if (sinLeer) Badge { Text("${conversacion.noLeidos}") }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BandejaPreview() {
    FundacionTextilTheme {
        BandejaContenido(
            estado = BandejaUiState.ConConversaciones(
                listOf(
                    Conversacion(1, 1, "Telar Verde", false, "¿Hacen arreglos de chaquetas?", Instant.now(), 2),
                    Conversacion(2, 2, "Retazos Ana", false, null, Instant.now().minusSeconds(90_000), 0),
                ),
            ),
            alAbrir = {},
            alReintentar = {},
        )
    }
}
