package com.ssoma.app.presentation.incidentes

import com.ssoma.app.core.i18n.t

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.media.ImageUtils
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.IncidenteRequest
import com.ssoma.app.data.model.ObraDto
import com.ssoma.app.data.repository.IncidenteRepository
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MAX_FOTOS_INCIDENTE = 5

data class IncidenteUiState(
    val obras: List<ObraDto> = emptyList(),
    val obraId: Int? = null,
    val tipo: String = "ACCIDENTE",
    val fecha: Long = System.currentTimeMillis(),
    val lat: Double? = null,
    val lng: Double? = null,
    val obteniendoUbicacion: Boolean = false,
    val categorias: List<String> = emptyList(),
    val categoria: String? = null,
    val gravedad: String? = null,
    val descripcion: String = "",
    val fotos: List<Bitmap> = emptyList(),
    val enviando: Boolean = false,
    val error: String? = null,
    val enviado: Boolean = false,
    // true = no había conexión y quedó guardado en el celular
    val guardadoOffline: Boolean = false
)

class IncidenteViewModel(
    private val repository: IncidenteRepository,
    private val inspeccionRepository: InspeccionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IncidenteUiState())
    val uiState: StateFlow<IncidenteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            when (val result = inspeccionRepository.getObras()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(obras = result.data, obraId = it.obraId ?: result.data.firstOrNull()?.id)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
        viewModelScope.launch {
            // La lista de categorías la define el backend para que app y dashboard usen las mismas
            when (val result = repository.getCategorias()) {
                is NetworkResult.Success -> _uiState.update { it.copy(categorias = result.data) }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun seleccionarTipo(tipo: String) = _uiState.update { it.copy(tipo = tipo) }

    fun cambiarFecha(millis: Long) = _uiState.update { it.copy(fecha = millis) }

    fun seleccionarCategoria(categoria: String) = _uiState.update { it.copy(categoria = categoria) }

    fun seleccionarGravedad(gravedad: String) = _uiState.update { it.copy(gravedad = gravedad) }

    fun cambiarDescripcion(valor: String) {
        if (valor.length <= 2000) _uiState.update { it.copy(descripcion = valor) }
    }

    fun buscandoUbicacion() = _uiState.update { it.copy(obteniendoUbicacion = true) }

    fun setUbicacion(lat: Double?, lng: Double?) =
        _uiState.update { it.copy(lat = lat ?: it.lat, lng = lng ?: it.lng, obteniendoUbicacion = false) }

    fun agregarFoto(bitmap: Bitmap?) {
        if (bitmap == null) return
        _uiState.update { if (it.fotos.size < MAX_FOTOS_INCIDENTE) it.copy(fotos = it.fotos + bitmap) else it }
    }

    fun quitarFoto(index: Int) = _uiState.update { it.copy(fotos = it.fotos.filterIndexed { i, _ -> i != index }) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    fun enviar() {
        val estado = _uiState.value
        val error = when {
            estado.obraId == null -> t("No hay una obra disponible para asociar el incidente")
            estado.fecha > System.currentTimeMillis() + 5 * 60_000 -> t("La fecha del incidente no puede ser futura")
            estado.categoria == null -> t("Selecciona el tipo de incidente")
            estado.gravedad == null -> t("Selecciona la gravedad")
            estado.descripcion.trim().length < 10 -> t("Describe lo ocurrido (mínimo 10 caracteres)")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val fotos = withContext(Dispatchers.Default) { estado.fotos.map { ImageUtils.aDataUrl(it) } }
            val request = IncidenteRequest(
                obraId = estado.obraId!!,
                tipo = estado.tipo,
                categoria = estado.categoria!!,
                gravedad = estado.gravedad!!,
                descripcion = estado.descripcion.trim(),
                fecha = Fechas.aIso(estado.fecha),
                lat = estado.lat,
                lng = estado.lng,
                fotos = fotos
            )
            when (val result = repository.crearOEncolar(request)) {
                is ResultadoEnvio.Enviado -> _uiState.update { it.copy(enviando = false, enviado = true) }
                is ResultadoEnvio.GuardadoOffline -> _uiState.update { it.copy(enviando = false, enviado = true, guardadoOffline = true) }
                is ResultadoEnvio.Error -> _uiState.update { it.copy(enviando = false, error = result.message) }
            }
        }
    }

    class Factory(
        private val repository: IncidenteRepository,
        private val inspeccionRepository: InspeccionRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IncidenteViewModel(repository, inspeccionRepository) as T
        }
    }
}
