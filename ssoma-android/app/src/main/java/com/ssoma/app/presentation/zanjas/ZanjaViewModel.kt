package com.ssoma.app.presentation.zanjas

import com.ssoma.app.core.i18n.t

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.media.ImageUtils
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.data.model.ChecklistItemDto
import com.ssoma.app.data.model.ObraDto
import com.ssoma.app.data.model.ZanjaRequest
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val ITEMS_CHECKLIST_ZANJA = listOf(
    "Entibado instalado correctamente",
    "Taludes estables",
    "Señalización de zona de trabajo",
    "Personal con EPP completo"
)

data class ZanjaUiState(
    val obras: List<ObraDto> = emptyList(),
    val obraId: Int? = null,
    val profundidad: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val obteniendoUbicacion: Boolean = false,
    val checklist: List<ChecklistItemDto> = ITEMS_CHECKLIST_ZANJA.map { ChecklistItemDto(it, false) },
    val foto: Bitmap? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    val guardado: Boolean = false,
    // true = no había conexión y quedó guardada en el celular
    val guardadoOffline: Boolean = false
)

class ZanjaViewModel(
    private val repository: InspeccionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ZanjaUiState())
    val uiState: StateFlow<ZanjaUiState> = _uiState.asStateFlow()

    init {
        cargarObras()
    }

    private fun cargarObras() {
        viewModelScope.launch {
            when (val result = repository.getObras()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(obras = result.data, obraId = it.obraId ?: result.data.firstOrNull()?.id)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun seleccionarObra(id: Int) = _uiState.update { it.copy(obraId = id) }

    fun cambiarProfundidad(valor: String) {
        // Solo dígitos y un separador decimal
        if (valor.isEmpty() || valor.matches(Regex("""\d{0,2}([.,]\d{0,2})?"""))) {
            _uiState.update { it.copy(profundidad = valor) }
        }
    }

    fun alternarItem(index: Int) = _uiState.update { estado ->
        estado.copy(checklist = estado.checklist.mapIndexed { i, c -> if (i == index) c.copy(cumple = !c.cumple) else c })
    }

    fun buscandoUbicacion() = _uiState.update { it.copy(obteniendoUbicacion = true) }

    fun setUbicacion(lat: Double?, lng: Double?, gpsActivado: Boolean = true) = _uiState.update {
        val error = when {
            lat != null -> null
            !gpsActivado -> t("La ubicación del celular está desactivada. Actívala y toca el ícono de ubicación.")
            else -> t("No se pudo obtener la ubicación. Acércate a una ventana o al exterior y toca el ícono de ubicación.")
        }
        it.copy(
            lat = lat ?: it.lat,
            lng = lng ?: it.lng,
            obteniendoUbicacion = false,
            error = error ?: it.error
        )
    }

    fun ubicacionDenegada() = _uiState.update {
        it.copy(obteniendoUbicacion = false, error = t("Se necesita el permiso de ubicación para registrar la inspección"))
    }

    fun setFoto(bitmap: Bitmap?) = _uiState.update { it.copy(foto = bitmap) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    fun guardar(firma: Bitmap?) {
        val estado = _uiState.value
        val profundidad = estado.profundidad.replace(',', '.').toDoubleOrNull()

        val error = when {
            estado.obraId == null -> t("No hay una obra disponible para asociar la inspección")
            profundidad == null || profundidad <= 0 || profundidad > 30 -> t("Ingresa una profundidad válida (mayor a 0 y hasta 30 m)")
            estado.lat == null || estado.lng == null -> t("Espera a que se obtenga la ubicación GPS")
            firma == null -> t("La firma del supervisor es obligatoria")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            // Comprimir imágenes fuera del hilo principal
            val (firmaUrl, fotoUrl) = withContext(Dispatchers.Default) {
                ImageUtils.aDataUrl(firma!!, Bitmap.CompressFormat.PNG, 100) to estado.foto?.let { ImageUtils.aDataUrl(it) }
            }
            val request = ZanjaRequest(
                obraId = estado.obraId!!,
                profundidad = profundidad!!,
                lat = estado.lat!!,
                lng = estado.lng!!,
                checklist = estado.checklist,
                firma = firmaUrl,
                foto = fotoUrl,
                observaciones = null
            )
            when (val result = repository.crearZanjaOEncolar(request)) {
                is ResultadoEnvio.Enviado -> _uiState.update { it.copy(guardando = false, guardado = true) }
                is ResultadoEnvio.GuardadoOffline -> _uiState.update { it.copy(guardando = false, guardado = true, guardadoOffline = true) }
                is ResultadoEnvio.Error -> _uiState.update { it.copy(guardando = false, error = result.message) }
            }
        }
    }

    class Factory(private val repository: InspeccionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ZanjaViewModel(repository) as T
        }
    }
}
