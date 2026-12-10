package com.ssoma.app.presentation.auth

import com.ssoma.app.core.i18n.t

import com.ssoma.app.SSOMAApp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.UsuarioDto
import com.ssoma.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _serverUrl = MutableStateFlow(repository.getServerUrl())
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    val isLoggedIn: Boolean
        get() = repository.isLoggedIn()

    val currentUser: UsuarioDto?
        get() = repository.getCurrentUser()

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error(t("Por favor ingresa email y contraseña"))
            return
        }

        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            when (val result = repository.login(email, pass)) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(result.data.usuario)
                }
                is NetworkResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is NetworkResult.Loading -> {
                    _uiState.value = AuthUiState.Loading
                }
            }
        }
    }

    fun register(nombre: String, email: String, pass: String) {
        if (nombre.isBlank() || email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error(t("Todos los campos son obligatorios"))
            return
        }
        if (pass.length < 6) {
            _uiState.value = AuthUiState.Error(t("La contraseña debe tener al menos 6 caracteres"))
            return
        }

        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            when (val result = repository.register(nombre, email, pass)) {
                is NetworkResult.Success -> {
                    _uiState.value = AuthUiState.Success(result.data.usuario)
                }
                is NetworkResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is NetworkResult.Loading -> {
                    _uiState.value = AuthUiState.Loading
                }
            }
        }
    }

    fun logout() {
        repository.logout()
        // Se borran las listas guardadas (historial, obras...) para que otra cuenta no las vea.
        // Los reportes pendientes NO se borran: se envían cuando su autor vuelva a entrar.
        SSOMAApp.instance.almacenLocal.limpiar()
        SSOMAApp.instance.sincronizador.actualizarListasPronto()
        SSOMAApp.instance.avisos.alCerrarSesion()
        _uiState.value = AuthUiState.Idle
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }

    fun updateServerUrl(url: String) {
        repository.updateServerUrl(url)
        _serverUrl.value = repository.getServerUrl()
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }
}
