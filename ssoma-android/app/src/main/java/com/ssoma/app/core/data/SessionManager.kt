package com.ssoma.app.core.data

import android.content.Context
import android.content.SharedPreferences
import com.ssoma.app.data.model.UsuarioDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private val _isLoggedIn = MutableStateFlow(getToken() != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn

    // Se pone en true cuando el servidor rechaza el token (vencido o inválido);
    // NavGraph lo escucha para mandar al usuario al login.
    private val _sesionExpirada = MutableStateFlow(false)
    val sesionExpirada: StateFlow<Boolean> = _sesionExpirada

    fun saveAuth(token: String, usuario: UsuarioDto) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putInt(KEY_USER_ID, usuario.id)
            .putString(KEY_USER_NOMBRE, usuario.nombre)
            .putString(KEY_USER_EMAIL, usuario.email)
            .putString(KEY_USER_ROL, usuario.rol)
            .apply()
        _isLoggedIn.value = true
        _sesionExpirada.value = false
    }

    // Llamado desde AuthInterceptor al recibir un 401. Puede llegar desde varios hilos a la vez,
    // por eso solo actúa si todavía hay un token guardado.
    @Synchronized
    fun expirarSesion() {
        if (getToken() == null) return
        clearSession()
        _sesionExpirada.value = true
    }

    fun avisoExpiracionMostrado() {
        _sesionExpirada.value = false
    }

    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }

    fun getUser(): UsuarioDto? {
        val id = prefs.getInt(KEY_USER_ID, -1)
        if (id == -1) return null
        return UsuarioDto(
            id = id,
            nombre = prefs.getString(KEY_USER_NOMBRE, "") ?: "",
            email = prefs.getString(KEY_USER_EMAIL, "") ?: "",
            rol = prefs.getString(KEY_USER_ROL, "CAMPO") ?: "CAMPO",
            activo = true
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NOMBRE)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_ROL)
            .apply()
        _isLoggedIn.value = false
    }

    fun getServerBaseUrl(): String {
        return prefs.getString(KEY_BASE_URL, DEFAULT_EMULATOR_URL) ?: DEFAULT_EMULATOR_URL
    }

    fun saveServerBaseUrl(url: String) {
        val formattedUrl = if (url.endsWith("/")) url else "$url/"
        prefs.edit().putString(KEY_BASE_URL, formattedUrl).apply()
    }

    companion object {
        private const val PREF_NAME = "ssoma_session_prefs"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NOMBRE = "user_nombre"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ROL = "user_rol"
        private const val KEY_BASE_URL = "server_base_url"

        // Servidor por defecto: viene de SERVER_URL en local.properties (Railway en la versión final).
        // Se puede cambiar desde la pantalla de bienvenida.
        val DEFAULT_EMULATOR_URL: String = com.ssoma.app.BuildConfig.SERVER_URL
    }
}
