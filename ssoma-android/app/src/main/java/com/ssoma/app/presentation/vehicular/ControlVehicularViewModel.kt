package com.ssoma.app.presentation.vehicular

import com.ssoma.app.core.i18n.t

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.media.ImageUtils
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.data.model.ChecklistItemDto
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.model.TrabajadorDto
import com.ssoma.app.data.model.VehicularRequest
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val DESVIOS = listOf("Desvío Norte", "Desvío Sur", "Desvío Este", "Desvío Oeste")

// Igual que el límite del backend (MAX_FOTOS_VEHICULAR)
const val MAX_FOTOS_VEHICULAR = 5

data class ControlVehicularUiState(
    val vigia: TrabajadorDto? = null,
    // Momento en que se registró al vigía (se muestra como "08:20 a. m.")
    val horaVigia: Long? = null,
    val buscandoVigia: Boolean = false,
    // Todos empiezan pendientes: el supervisor marca los que ya verificó en campo
    val desvios: List<ChecklistItemDto> = DESVIOS.map { ChecklistItemDto(it, false) },
    val fotos: List<Bitmap> = emptyList(),
    val lat: Double? = null,
    val lng: Double? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    val guardado: InspeccionDto? = null,
    // true = no había conexión y quedó guardado en el celular
    val guardadoOffline: Boolean = false
)

class ControlVehicularViewModel(
    private val repository: InspeccionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ControlVehicularUiState())
    val uiState: StateFlow<ControlVehicularUiState> = _uiState.asStateFlow()

    fun buscarVigia(codigo: String) {
        if (codigo.isBlank()) return
        _uiState.update { it.copy(buscandoVigia = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.getTrabajadorPorQr(codigo)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(vigia = result.data, horaVigia = System.currentTimeMillis(), buscandoVigia = false)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(buscandoVigia = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun quitarVigia() = _uiState.update { it.copy(vigia = null, horaVigia = null) }

    fun alternarDesvio(index: Int) = _uiState.update { estado ->
        estado.copy(desvios = estado.desvios.mapIndexed { i, d -> if (i == index) d.copy(cumple = !d.cumple) else d })
    }

    fun agregarFoto(bitmap: Bitmap?) {
        if (bitmap == null) return
        _uiState.update { if (it.fotos.size < MAX_FOTOS_VEHICULAR) it.copy(fotos = it.fotos + bitmap) else it }
    }

    fun quitarFoto(index: Int) = _uiState.update { it.copy(fotos = it.fotos.filterIndexed { i, _ -> i != index }) }

    fun setUbicacion(lat: Double?, lng: Double?) = _uiState.update { it.copy(lat = lat ?: it.lat, lng = lng ?: it.lng) }

    fun mostrarError(mensaje: String) = _uiState.update { it.copy(error = mensaje) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    fun guardar() {
        val estado = _uiState.value
        val error = when {
            estado.vigia == null -> t("Registra al vigía escaneando su QR")
            estado.fotos.isEmpty() -> t("Toma al menos una foto de la señalización")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val fotos = withContext(Dispatchers.Default) { estado.fotos.map { ImageUtils.aDataUrl(it) } }
            val request = VehicularRequest(
                trabajadorId = estado.vigia!!.id,
                checklist = estado.desvios,
                fotos = fotos,
                lat = estado.lat,
                lng = estado.lng
            )
            when (val result = repository.crearVehicularOEncolar(request, estado.vigia!!.nombre)) {
                is ResultadoEnvio.Enviado -> _uiState.update { it.copy(guardando = false, guardado = result.data) }
                is ResultadoEnvio.GuardadoOffline -> _uiState.update { it.copy(guardando = false, guardadoOffline = true) }
                is ResultadoEnvio.Error -> _uiState.update { it.copy(guardando = false, error = result.message) }
            }
        }
    }

    class Factory(private val repository: InspeccionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ControlVehicularViewModel(repository) as T
        }
    }
}
