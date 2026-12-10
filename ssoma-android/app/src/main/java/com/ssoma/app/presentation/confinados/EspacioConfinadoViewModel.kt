package com.ssoma.app.presentation.confinados

import com.ssoma.app.core.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.EspacioConfinadoRequest
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.model.TrabajadorDto
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Gas { H2S, O2, LEL }

// Mismos límites que el backend (src/validators/inspeccion.validator.js); el servidor decide al final
object LimitesGas {
    fun esSeguro(gas: Gas, valor: Double): Boolean = when (gas) {
        Gas.O2 -> valor in 19.5..23.5
        Gas.H2S -> valor < 10
        Gas.LEL -> valor < 10
    }
}

data class EspacioConfinadoUiState(
    val trabajador: TrabajadorDto? = null,
    val buscandoTrabajador: Boolean = false,
    val gases: Map<Gas, String> = mapOf(Gas.H2S to "", Gas.O2 to "", Gas.LEL to ""),
    val lugar: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val registrando: Boolean = false,
    val activos: List<InspeccionDto> = emptyList(),
    val finalizandoId: Int? = null,
    val error: String? = null,
    val mensaje: String? = null
)

fun String.aNumero(): Double? = replace(',', '.').toDoubleOrNull()

class EspacioConfinadoViewModel(
    private val repository: InspeccionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EspacioConfinadoUiState())
    val uiState: StateFlow<EspacioConfinadoUiState> = _uiState.asStateFlow()

    init {
        cargarActivos()
    }

    // Ingresos sin salida registrada (permite retomar el cronómetro al volver a la pantalla)
    fun cargarActivos() {
        viewModelScope.launch {
            when (val result = repository.getConfinadosActivos()) {
                is NetworkResult.Success -> _uiState.update { it.copy(activos = result.data) }
                is NetworkResult.Error -> _uiState.update { it.copy(error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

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

    fun cambiarGas(gas: Gas, valor: String) {
        if (valor.isEmpty() || valor.matches(Regex("""\d{0,3}([.,]\d{0,2})?"""))) {
            _uiState.update { it.copy(gases = it.gases + (gas to valor)) }
        }
    }

    fun cambiarLugar(valor: String) {
        if (valor.length <= 150) _uiState.update { it.copy(lugar = valor) }
    }

    fun setUbicacion(lat: Double?, lng: Double?) = _uiState.update { it.copy(lat = lat ?: it.lat, lng = lng ?: it.lng) }

    fun mostrarError(mensaje: String) = _uiState.update { it.copy(error = mensaje) }

    fun limpiarMensajes() = _uiState.update { it.copy(error = null, mensaje = null) }

    fun registrarIngreso() {
        val estado = _uiState.value
        val h2s = estado.gases[Gas.H2S]?.aNumero()
        val o2 = estado.gases[Gas.O2]?.aNumero()
        val lel = estado.gases[Gas.LEL]?.aNumero()

        val error = when {
            estado.trabajador == null -> t("Escanea el QR del trabajador antes de registrar el ingreso")
            h2s == null || o2 == null || lel == null -> t("Ingresa las tres mediciones de gases (H₂S, O₂ y LEL)")
            estado.lugar.isBlank() -> t("Indica el lugar del espacio confinado")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(registrando = true, error = null) }
        viewModelScope.launch {
            val request = EspacioConfinadoRequest(
                trabajadorId = estado.trabajador!!.id,
                h2s = h2s!!,
                o2 = o2!!,
                lel = lel!!,
                lugar = estado.lugar.trim(),
                lat = estado.lat,
                lng = estado.lng
            )
            when (val result = repository.registrarIngresoConfinado(request)) {
                is NetworkResult.Success -> _uiState.update {
                    // Formulario limpio para el siguiente trabajador; se mantiene el lugar
                    it.copy(
                        registrando = false,
                        trabajador = null,
                        gases = EspacioConfinadoUiState().gases,
                        activos = it.activos + result.data,
                        mensaje = t("Ingreso registrado: ${request.lugar}")
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(registrando = false, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun finalizarSalida(id: Int) {
        _uiState.update { it.copy(finalizandoId = id, error = null) }
        viewModelScope.launch {
            when (val result = repository.registrarSalida(id)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        finalizandoId = null,
                        activos = it.activos.filterNot { a -> a.id == id },
                        mensaje = t("Salida registrada: ${result.data.trabajador?.nombre ?: ""}")
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(finalizandoId = null, error = result.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    class Factory(private val repository: InspeccionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EspacioConfinadoViewModel(repository) as T
        }
    }
}
