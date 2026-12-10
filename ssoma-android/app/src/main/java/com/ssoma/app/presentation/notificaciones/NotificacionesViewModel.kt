package com.ssoma.app.presentation.notificaciones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.NotificacionDto
import com.ssoma.app.data.repository.NotificacionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificacionesUiState(
    val notificaciones: List<NotificacionDto> = emptyList(),
    val noLeidas: Int = 0,
    val cargando: Boolean = false,
    val error: String? = null
)

class NotificacionesViewModel(
    private val repository: NotificacionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificacionesUiState())
    val uiState: StateFlow<NotificacionesUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.listar()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        notificaciones = result.data.notificaciones,
                        noLeidas = result.data.noLeidas,
                        cargando = false
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    // Se marca como leída en pantalla al instante; el servidor confirma después
    fun marcarLeida(notificacion: NotificacionDto) {
        if (notificacion.leida) return
        _uiState.update { estado ->
            estado.copy(
                notificaciones = estado.notificaciones.map { if (it.id == notificacion.id) it.copy(leida = true) else it },
                noLeidas = (estado.noLeidas - 1).coerceAtLeast(0)
            )
        }
        viewModelScope.launch {
            val result = repository.marcarLeida(notificacion.id)
            if (result is NetworkResult.Success) _uiState.update { it.copy(noLeidas = result.data.noLeidas) }
        }
    }

    fun marcarTodas() {
        viewModelScope.launch {
            when (val result = repository.marcarTodas()) {
                is NetworkResult.Success -> _uiState.update { estado ->
                    estado.copy(notificaciones = estado.notificaciones.map { it.copy(leida = true) }, noLeidas = 0)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    class Factory(private val repository: NotificacionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotificacionesViewModel(repository) as T
        }
    }
}
