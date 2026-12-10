package com.ssoma.app.presentation.mapa

import com.ssoma.app.core.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.MapaDto
import com.ssoma.app.data.model.ZonaMapaDto
import com.ssoma.app.data.model.ZonaRequest
import com.ssoma.app.data.repository.MapaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Capas que se pueden prender/apagar desde la leyenda "Puntos de interés"
enum class CapaMapa { PERSONAL, INCIDENTES, ZONAS_RIESGO, AREAS_SEGURAS }

data class PuntoGps(val lat: Double, val lng: Double)

data class MapaUiState(
    val cargando: Boolean = true,
    val mapa: MapaDto? = null,
    val capasVisibles: Set<CapaMapa> = CapaMapa.values().toSet(),
    val miUbicacion: PuntoGps? = null,
    // Punto donde se mantuvo presionado el mapa: abre el diálogo para crear una zona
    val nuevaZonaEn: PuntoGps? = null,
    // Zona tocada: abre el diálogo con su información (y "Eliminar" para admin/jefe)
    val zonaSeleccionada: ZonaMapaDto? = null,
    val guardandoZona: Boolean = false,
    // Aumenta cada vez que hay que volver a encuadrar el mapa (carga inicial / "mi ubicación")
    val encuadre: Int = 0,
    val error: String? = null,
    val mensaje: String? = null
)

class MapaViewModel(
    private val repository: MapaRepository,
    val puedeEditarZonas: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapaUiState())
    val uiState: StateFlow<MapaUiState> = _uiState.asStateFlow()

    init {
        cargar(encuadrar = true)
    }

    fun cargar(encuadrar: Boolean = false) {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            when (val r = repository.obtener()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(cargando = false, mapa = r.data, encuadre = if (encuadrar) it.encuadre + 1 else it.encuadre)
                }
                is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun alternarCapa(capa: CapaMapa) = _uiState.update {
        it.copy(capasVisibles = if (capa in it.capasVisibles) it.capasVisibles - capa else it.capasVisibles + capa)
    }

    fun setMiUbicacion(lat: Double, lng: Double) = _uiState.update {
        it.copy(miUbicacion = PuntoGps(lat, lng), encuadre = it.encuadre + 1)
    }

    fun pedirNuevaZona(lat: Double, lng: Double) {
        if (puedeEditarZonas) _uiState.update { it.copy(nuevaZonaEn = PuntoGps(lat, lng)) }
    }

    fun cancelarNuevaZona() = _uiState.update { it.copy(nuevaZonaEn = null) }

    fun crearZona(nombre: String, tipo: String, radio: Double, descripcion: String?) {
        val punto = _uiState.value.nuevaZonaEn ?: return
        _uiState.update { it.copy(guardandoZona = true, error = null) }
        viewModelScope.launch {
            val request = ZonaRequest(
                nombre = nombre.trim(),
                tipo = tipo,
                descripcion = descripcion?.trim()?.ifBlank { null },
                lat = punto.lat,
                lng = punto.lng,
                radio = radio,
                obraId = _uiState.value.mapa?.obra?.id
            )
            when (val r = repository.crearZona(request)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            guardandoZona = false,
                            nuevaZonaEn = null,
                            mapa = it.mapa?.copy(zonas = listOf(r.data) + it.mapa.zonas),
                            mensaje = t("Zona \"${r.data.nombre}\" creada")
                        )
                    }
                }
                is NetworkResult.Error -> _uiState.update { it.copy(guardandoZona = false, error = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun seleccionarZona(zona: ZonaMapaDto?) = _uiState.update { it.copy(zonaSeleccionada = zona) }

    fun eliminarZona(zona: ZonaMapaDto) {
        _uiState.update { it.copy(guardandoZona = true, error = null) }
        viewModelScope.launch {
            when (val r = repository.eliminarZona(zona.id)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        guardandoZona = false,
                        zonaSeleccionada = null,
                        mapa = it.mapa?.copy(zonas = it.mapa.zonas.filter { z -> z.id != zona.id }),
                        mensaje = t("Zona eliminada")
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(guardandoZona = false, error = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun mostrarError(mensaje: String) = _uiState.update { it.copy(error = mensaje) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    class Factory(
        private val repository: MapaRepository,
        private val puedeEditarZonas: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapaViewModel(repository, puedeEditarZonas) as T
        }
    }
}
