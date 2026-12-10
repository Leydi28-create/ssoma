package com.ssoma.app.presentation.auth

import com.ssoma.app.data.model.UsuarioDto

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Success(val usuario: UsuarioDto) : AuthUiState
    data class Error(val message: String) : AuthUiState
}
