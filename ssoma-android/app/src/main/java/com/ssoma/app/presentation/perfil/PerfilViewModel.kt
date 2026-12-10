package com.ssoma.app.presentation.perfil

import com.ssoma.app.core.i18n.t

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.EstadisticasDto
import com.ssoma.app.data.model.UsuarioDto
import com.ssoma.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Qué diálogo está abierto
enum class DialogoPerfil { NINGUNO, NOMBRE, PASSWORD, CERRAR_SESION }

data class PerfilUiState(
    // Se muestra de inmediato lo guardado en el celular y se refresca con el servidor
    val usuario: UsuarioDto? = null,
    val estadisticas: EstadisticasDto? = null,
    val cargando: Boolean = true,
    val dialogo: DialogoPerfil = DialogoPerfil.NINGUNO,
    val guardando: Boolean = false,
    // Error dentro del diálogo abierto (contraseña incorrecta, nombre inválido...)
    val errorDialogo: String? = null,
    val error: String? = null,
    val mensaje: String? = null
)

class PerfilViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState(usuario = repository.getCurrentUser()))
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val rolAnterior = _uiState.value.usuario?.rol
            when (val r = repository.obtenerPerfil()) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(
                        cargando = false,
                        usuario = r.data.aUsuario(),
                        estadisticas = r.data.estadisticas,
                        mensaje = if (rolAnterior != null && rolAnterior != r.data.rol) t("Tu rol fue actualizado") else it.mensaje
                    )
                }
                is NetworkResult.Error -> _uiState.update { it.copy(cargando = false, error = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun abrir(dialogo: DialogoPerfil) = _uiState.update { it.copy(dialogo = dialogo, errorDialogo = null) }

    fun cerrarDialogo() = _uiState.update { it.copy(dialogo = DialogoPerfil.NINGUNO, errorDialogo = null) }

    fun guardarNombre(nombre: String) {
        val limpio = nombre.trim()
        if (limpio.length < 2) {
            _uiState.update { it.copy(errorDialogo = t("El nombre debe tener al menos 2 caracteres")) }
            return
        }
        _uiState.update { it.copy(guardando = true, errorDialogo = null) }
        viewModelScope.launch {
            when (val r = repository.actualizarNombre(limpio)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(guardando = false, dialogo = DialogoPerfil.NINGUNO, usuario = r.data, mensaje = t("Nombre actualizado"))
                }
                is NetworkResult.Error -> _uiState.update { it.copy(guardando = false, errorDialogo = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun cambiarPassword(actual: String, nueva: String, confirmar: String) {
        val error = when {
            actual.isEmpty() -> t("Ingresa tu contraseña actual")
            nueva.length < 6 -> t("La nueva contraseña debe tener al menos 6 caracteres")
            nueva != confirmar -> t("Las contraseñas nuevas no coinciden")
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(errorDialogo = error) }
            return
        }
        _uiState.update { it.copy(guardando = true, errorDialogo = null) }
        viewModelScope.launch {
            when (val r = repository.cambiarPassword(actual, nueva)) {
                is NetworkResult.Success -> _uiState.update {
                    it.copy(guardando = false, dialogo = DialogoPerfil.NINGUNO, mensaje = t("Contraseña actualizada"))
                }
                is NetworkResult.Error -> _uiState.update { it.copy(guardando = false, errorDialogo = r.message) }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    fun limpiarError() = _uiState.update { it.copy(error = null) }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PerfilViewModel(repository) as T
        }
    }
}
