package com.ssoma.app.data.repository

import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.data.model.NoLeidasResponse
import com.ssoma.app.data.model.NotificacionesResponse

class NotificacionRepository(
    private val sessionManager: SessionManager
) {

    // Se obtiene en cada llamada porque Retrofit se reconstruye si cambia la URL del servidor
    private val api get() = ApiClient.notificacionApiService

    suspend fun listar(): NetworkResult<NotificacionesResponse> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.listar() }

    suspend fun contarNoLeidas(): NetworkResult<NoLeidasResponse> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.contarNoLeidas() }

    suspend fun marcarLeida(id: Int): NetworkResult<NoLeidasResponse> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.marcarLeida(id) }

    suspend fun marcarTodas(): NetworkResult<NoLeidasResponse> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.marcarTodas() }
}
