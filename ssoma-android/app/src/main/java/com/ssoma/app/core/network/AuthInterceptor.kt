package com.ssoma.app.core.network

import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.data.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val sessionManager: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val requestBuilder = chain.request().newBuilder()
        val token = sessionManager.getToken()

        if (!token.isNullOrBlank()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }
        requestBuilder.addHeader("Accept", "application/json")
        requestBuilder.addHeader("Content-Type", "application/json")

        val response = chain.proceed(requestBuilder.build())

        // 401 con token enviado = la sesión venció (dura 8 h) o el token ya no es válido.
        // Se excluyen login y registro: ahí un 401 significa "contraseña incorrecta".
        val ruta = chain.request().url.encodedPath
        val esRutaAuth = ruta.endsWith("/auth/login") || ruta.endsWith("/auth/register")
        if (response.code == 401 && !token.isNullOrBlank() && !esRutaAuth) {
            sessionManager.expirarSesion()
        }

        return response
    }
}
