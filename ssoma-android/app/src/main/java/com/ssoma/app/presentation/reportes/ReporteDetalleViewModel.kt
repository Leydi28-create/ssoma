package com.ssoma.app.presentation.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.IncidenteDto
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.repository.IncidenteRepository
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Solo estos roles pueden aprobar o devolver a revisión (igual que en el backend)
val ROLES_APROBACION = setOf("ADMIN", "JEFE_SEGURIDAD")

data class ReporteDetalleUiState(
    val cargando: Boolean = true,
    // Solo uno de los dos tiene valor, según el origen del reporte
    val inspeccion: InspeccionDto? = null,
    val incidente: IncidenteDto? = null,
    val cambiandoEstado: Boolean = false,
    // true si en esta pantalla se cambió el estado: la lista debe recargarse al volver
    val estadoCambiado: Boolean = false,
    val error: String? = null
) {
    val estado: String? get() = inspeccion?.estado ?: incidente?.estado
}

class ReporteDetalleViewModel(
    private val origen: String,
    private val id: Int,
    private val inspeccionRepository: InspeccionRepository,
    private val incidenteRepository: IncidenteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReporteDetalleUiState())
    val uiState: StateFlow<ReporteDetalleUiState> = _uiState.asStateFlow()

    private val esIncidente get() = origen == "INCIDENTE"

    init {
        cargar()
    }

    fun cargar() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            if (esIncidente) {
                when (val r = incidenteRepository.obtener(id)) {
                    is NetworkResult.Success -> _uiState.update { it.copy(cargando = false, incidente = r.data) }
                    is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = r.message) }
                    is NetworkResult.Loading -> Unit
                }
            } else {
                when (val r = inspeccionRepository.obtener(id)) {
                    is NetworkResult.Success -> _uiState.update { it.copy(cargando = false, inspeccion = r.data) }
                    is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = r.message) }
                    is NetworkResult.Loading -> Unit
                }
            }
        }
    }

    // Alterna entre APROBADO y EN_REVISION
    fun alternarEstado() {
        val actual = _uiState.value.estado ?: return
        val nuevo = if (actual == "APROBADO") "EN_REVISION" else "APROBADO"
        _uiState.update { it.copy(cambiandoEstado = true, error = null) }
        viewModelScope.launch {
            // La respuesta del PATCH no trae todo el detalle: solo se actualiza el estado en pantalla
            val resultado = if (esIncidente) incidenteRepository.cambiarEstado(id, nuevo)
            else inspeccionRepository.cambiarEstado(id, nuevo)
            when (resultado) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        cambiandoEstado = false,
                        estadoCambiado = true,
                        inspeccion = it.inspeccion?.copy(estado = nuevo),
                        incidente = it.incidente?.copy(estado = nuevo)
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(cambiandoEstado = false, error = resultado.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    class Factory(
        private val origen: String,
        private val id: Int,
        private val inspeccionRepository: InspeccionRepository,
        private val incidenteRepository: IncidenteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReporteDetalleViewModel(origen, id, inspeccionRepository, incidenteRepository) as T
        }
    }
}
