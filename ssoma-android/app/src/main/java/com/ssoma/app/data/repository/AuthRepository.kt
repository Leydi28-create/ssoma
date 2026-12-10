package com.ssoma.app.data.repository

import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.core.network.mensajeErrorConexion
import com.ssoma.app.core.network.parseErrorMessage
import com.ssoma.app.data.model.ActualizarPerfilRequest
import com.ssoma.app.data.model.AuthResponse
import com.ssoma.app.data.model.CambiarPasswordRequest
import com.ssoma.app.data.model.MensajeDto
import com.ssoma.app.data.model.PerfilDto
import com.ssoma.app.data.model.LoginRequest
import com.ssoma.app.data.model.RegisterRequest
import com.ssoma.app.data.model.UsuarioDto
import com.ssoma.app.data.remote.AuthApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class AuthRepository(
    private val sessionManager: SessionManager
) {

    // Se obtiene en cada llamada para usar la URL actual si se cambia desde la configuración
    private val api: AuthApiService get() = ApiClient.authApiService

    suspend fun login(email: String, pass: String): NetworkResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = api.login(LoginRequest(email.trim(), pass))
                handleAuthResponse(response)
            } catch (e: Exception) {
                NetworkResult.Error(mensajeErrorConexion(e, sessionManager.getServerBaseUrl()))
            }
        }

    suspend fun register(nombre: String, email: String, pass: String): NetworkResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = api.register(RegisterRequest(nombre.trim(), email.trim(), pass))
                handleAuthResponse(response)
            } catch (e: Exception) {
                NetworkResult.Error(mensajeErrorConexion(e, sessionManager.getServerBaseUrl()))
            }
        }

    private fun handleAuthResponse(response: Response<AuthResponse>): NetworkResult<AuthResponse> {
        return if (response.isSuccessful && response.body() != null) {
            val body = response.body()!!
            // Guardar token y usuario en el almacenamiento local
            sessionManager.saveAuth(body.token, body.usuario)
            NetworkResult.Success(body)
        } else {
            val errorMsg = parseErrorMessage(response)
            NetworkResult.Error(errorMsg, response.code())
        }
    }

    // Trae datos frescos y los guarda: así un cambio de nombre o de rol se ve en toda la app
    suspend fun obtenerPerfil(): NetworkResult<PerfilDto> {
        val resultado = llamarApi(sessionManager.getServerBaseUrl()) { api.getPerfil() }
        if (resultado is NetworkResult.Success) {
            val perfil = resultado.data
            sessionManager.saveAuth(perfil.token ?: sessionManager.getToken().orEmpty(), perfil.aUsuario())
        }
        return resultado
    }

    suspend fun actualizarNombre(nombre: String): NetworkResult<UsuarioDto> {
        val resultado = llamarApi(sessionManager.getServerBaseUrl()) { api.actualizarPerfil(ActualizarPerfilRequest(nombre)) }
        if (resultado is NetworkResult.Success) {
            sessionManager.saveAuth(sessionManager.getToken().orEmpty(), resultado.data)
        }
        return resultado
    }

    suspend fun cambiarPassword(actual: String, nueva: String): NetworkResult<MensajeDto> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.cambiarPassword(CambiarPasswordRequest(actual, nueva)) }

    fun getCurrentUser(): UsuarioDto? = sessionManager.getUser()

    fun isLoggedIn(): Boolean = sessionManager.getToken() != null

    fun logout() {
        sessionManager.clearSession()
    }

    fun updateServerUrl(newUrl: String) {
        sessionManager.saveServerBaseUrl(newUrl)
        com.ssoma.app.core.network.ApiClient.rebuildRetrofit()
    }

    fun getServerUrl(): String = sessionManager.getServerBaseUrl()
}
