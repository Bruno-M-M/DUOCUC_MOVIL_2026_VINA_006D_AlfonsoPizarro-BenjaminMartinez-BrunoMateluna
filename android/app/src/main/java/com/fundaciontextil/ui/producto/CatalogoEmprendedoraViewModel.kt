package com.fundaciontextil.ui.producto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.repository.CatalogoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface CatalogoUiState {
    data object Cargando : CatalogoUiState
    data object Vacio : CatalogoUiState
    data class Error(val mensaje: String) : CatalogoUiState
    data class ConProductos(val productos: List<Producto>) : CatalogoUiState
}

class CatalogoEmprendedoraViewModel(
    private val repositorio: CatalogoRepository,
    private val emprendedoraId: Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CatalogoUiState>(CatalogoUiState.Cargando)
    val uiState: StateFlow<CatalogoUiState> = _uiState.asStateFlow()

    private var trabajoCarga: Job? = null

    init {
        cargar()
    }

    fun cargar() {
        trabajoCarga?.cancel()
        _uiState.value = CatalogoUiState.Cargando
        trabajoCarga = viewModelScope.launch {
            repositorio.productosDe(emprendedoraId)
                .catch { _uiState.value = CatalogoUiState.Error(MENSAJE_ERROR) }
                .collect { lista ->
                    _uiState.value =
                        if (lista.isEmpty()) CatalogoUiState.Vacio else CatalogoUiState.ConProductos(lista)
                }
        }
    }

    companion object {
        const val MENSAJE_ERROR = "No pudimos cargar los productos"

        fun factory(emprendedoraId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { CatalogoEmprendedoraViewModel(ServiceLocator.catalogoRepository, emprendedoraId) }
        }
    }
}