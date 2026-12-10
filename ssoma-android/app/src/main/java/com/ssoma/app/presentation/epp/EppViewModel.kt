package com.ssoma.app.presentation.epp

import com.ssoma.app.core.i18n.t

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.media.ImageUtils
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.data.model.ChecklistItemDto
import com.ssoma.app.data.model.EppRequest
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.model.TrabajadorDto
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val ITEMS_EPP = listOf(
    "Casco de seguridad",
    "Guantes",
    "Chaleco reflectivo",
    "Arnés de seguridad",
    "Calzado de seguridad"
)

data class EppUiState(
    val trabajador: TrabajadorDto? = null,
    val buscandoTrabajador: Boolean = false,
    // Por defecto nada cumple: el supervisor marca lo que el trabajador sí tiene puesto
    val checklist: List<ChecklistItemDto> = ITEMS_EPP.map { ChecklistItemDto(it, false) },
    val foto: Bitmap? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    val guardado: InspeccionDto? = null,
    // true = no había conexión y quedó guardado en el celular
    val guardadoOffline: Boolean = false
)

class EppViewModel(
    private val repository: InspeccionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EppUiState())
    val uiState: StateFlow<EppUiState> = _uiState.asStateFlow()

    fun buscarTrabajador(codigo: String) {
        if (codigo.isBlank()) return
        _uiState.update { it.copy(buscandoTrabajador = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.getTrabajadorPorQr(codigo)) {
                is NetworkResult.Success -> _uiState.update { it.copy(trabajador = result.data, buscandoTrabajador = false) }
                is NetworkResult.Error -> _uiState.update { it.copy(buscandoTrabajador = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun quitarTrabajador() = _uiState.update { it.copy(trabajador = null) }

    fun alternarItem(index: Int) = _uiState.update { estado ->
        estado.copy(checklist = estado.checklist.mapIndexed { i, c -> if (i == index) c.copy(cumple = !c.cumple) else c })
    }

    fun setFoto(bitmap: Bitmap?) = _uiState.update { it.copy(foto = bitmap) }

    fun setUbicacion(lat: Double?, lng: Double?) = _uiState.update { it.copy(lat = lat ?: it.lat, lng = lng ?: it.lng) }

    fun mostrarError(mensaje: String) = _uiState.update { it.copy(error = mensaje) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    fun guardar() {
        val estado = _uiState.value
        val error = when {
            estado.trabajador == null -> t("Escanea el QR del trabajador")
            estado.foto == null -> t("Toma la foto de evidencia del trabajador con su EPP")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val foto = withContext(Dispatchers.Default) { ImageUtils.aDataUrl(estado.foto!!) }
            val request = EppRequest(
                trabajadorId = estado.trabajador!!.id,
                checklist = estado.checklist,
                foto = foto,
                lat = estado.lat,
                lng = estado.lng
            )
            when (val result = repository.crearEppOEncolar(request, estado.trabajador!!.nombre)) {
                is ResultadoEnvio.Enviado -> _uiState.update { it.copy(guardando = false, guardado = result.data) }
                is ResultadoEnvio.GuardadoOffline -> _uiState.update { it.copy(guardando = false, guardadoOffline = true) }
                is ResultadoEnvio.Error -> _uiState.update { it.copy(guardando = false, error = result.message) }
            }
        }
    }

    class Factory(private val repository: InspeccionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EppViewModel(repository) as T
        }
    }
}
