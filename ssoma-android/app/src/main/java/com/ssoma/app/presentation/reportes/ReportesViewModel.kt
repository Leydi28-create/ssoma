package com.ssoma.app.presentation.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.offline.ColaPendientes
import com.ssoma.app.core.offline.ReportePendiente
import com.ssoma.app.core.offline.Sincronizador
import com.ssoma.app.data.model.ReporteDto
import com.ssoma.app.data.repository.ReporteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Pestañas del historial: etiqueta visible -> valor de "tipo" en la API (null = todos)
val FILTROS_REPORTE: List<Pair<String, String?>> = listOf(
    "Todos" to null,
    "Zanjas" to "ZANJA",
    "Confinados" to "ESPACIO_CONFINADO",
    "EPP" to "EPP",
    "Vehicular" to "VEHICULAR",
    "Incidentes" to "INCIDENTE"
)

data class ReportesUiState(
    val filtro: String? = null,
    val reportes: List<ReporteDto> = emptyList(),
    // Llenados sin conexión, todavía no enviados (solo los de este usuario y del filtro elegido)
    val pendientes: List<ReportePendiente> = emptyList(),
    // true = sin conexión: se muestra la última lista guardada en el celular
    val desdeCopiaLocal: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null
)

class ReportesViewModel(
    private val repository: ReporteRepository,
    private val cola: ColaPendientes,
    private val sincronizador: Sincronizador
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportesUiState())
    val uiState: StateFlow<ReportesUiState> = _uiState.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
        viewModelScope.launch {
            var anteriores = -1
            cola.pendientes.collect { todos ->
                val mios = cola.delUsuarioActual(todos)
                _uiState.update { it.copy(pendientes = filtrar(mios, it.filtro)) }
                // Si bajó la cantidad es que se enviaron: recargar para verlos ya en el servidor
                if (anteriores != -1 && mios.size < anteriores) cargar()
                anteriores = mios.size
            }
        }
    }

    private fun filtrar(lista: List<ReportePendiente>, tipo: String?) =
        if (tipo == null) lista else lista.filter { it.tipo == tipo }

    fun enviarAhora() = sincronizador.enviarAhora()

    fun descartar(id: String) = cola.quitar(id)

    fun cambiarFiltro(tipo: String?) {
        if (tipo == _uiState.value.filtro) return
        _uiState.update {
            it.copy(filtro = tipo, reportes = emptyList(), pendientes = filtrar(cola.delUsuarioActual(), tipo))
        }
        cargar()
    }

    fun cargar() {
        // Si el usuario cambia de pestaña rápido, se cancela la carga anterior para no mezclar resultados
        carga?.cancel()
        val tipo = _uiState.value.filtro
        _uiState.update { it.copy(cargando = true, error = null) }
        carga = viewModelScope.launch {
            when (val result = repository.listar(tipo)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(reportes = result.data.reportes, desdeCopiaLocal = result.data.desdeCopiaLocal, cargando = false)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    class Factory(
        private val repository: ReporteRepository,
        private val cola: ColaPendientes,
        private val sincronizador: Sincronizador
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportesViewModel(repository, cola, sincronizador) as T
        }
    }
}
