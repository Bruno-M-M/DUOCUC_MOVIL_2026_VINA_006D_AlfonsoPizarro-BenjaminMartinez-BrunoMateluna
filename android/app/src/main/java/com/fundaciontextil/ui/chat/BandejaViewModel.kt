package com.fundaciontextil.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Conversacion
import com.fundaciontextil.data.remote.ChatRemoteRepository
import com.fundaciontextil.data.remote.MensajesChat
import com.fundaciontextil.data.remote.ResultadoRemoto
import com.fundaciontextil.data.remote.mensajeDeChat
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BandejaUiState {
    data object Cargando : BandejaUiState
    data object Vacia : BandejaUiState
    data class Error(val mensaje: String) : BandejaUiState
    data class ConConversaciones(val conversaciones: List<Conversacion>) : BandejaUiState
}

class BandejaViewModel(
    private val chat: ChatRemoteRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<BandejaUiState>(BandejaUiState.Cargando)
    val uiState: StateFlow<BandejaUiState> = _uiState.asStateFlow()

    private var trabajo: Job? = null

    // La pantalla la llama al abrirse y cada 15 segundos mientras está visible.
    fun cargar() {
        if (trabajo?.isActive == true) return
        trabajo = viewModelScope.launch {
            val resultado = chat.bandeja()
            val actual = _uiState.value
            _uiState.value = when {
                resultado is ResultadoRemoto.Exito && resultado.datos.isEmpty() -> BandejaUiState.Vacia
                resultado is ResultadoRemoto.Exito -> BandejaUiState.ConConversaciones(resultado.datos)
                // Si una actualización falla, se sigue mostrando la lista que ya estaba.
                actual is BandejaUiState.ConConversaciones -> actual
                else -> BandejaUiState.Error(resultado.mensajeDeChat() ?: MensajesChat.SERVIDOR)
            }
        }
    }

    fun reintentar() {
        _uiState.value = BandejaUiState.Cargando
        cargar()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { BandejaViewModel(ServiceLocator.chatRepository) }
        }
    }
}
