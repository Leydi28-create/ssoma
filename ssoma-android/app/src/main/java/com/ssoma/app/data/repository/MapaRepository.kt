package com.ssoma.app.data.repository

import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.data.model.MapaDto
import com.ssoma.app.data.model.ZonaMapaDto
import com.ssoma.app.data.model.ZonaRequest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

class MapaRepository(
    private val sessionManager: SessionManager
) {

    // Se obtiene en cada llamada porque Retrofit se reconstruye si cambia la URL del servidor
    private val api get() = ApiClient.mapaApiService

    suspend fun obtener(obraId: Int? = null): NetworkResult<MapaDto> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.obtener(obraId) }

    suspend fun crearZona(request: ZonaRequest): NetworkResult<ZonaMapaDto> =
        llamarApi(sessionManager.getServerBaseUrl()) { api.crearZona(request) }

    // El DELETE responde 204 sin cuerpo y toNetworkResult exige body: se convierte el éxito en Unit
    suspend fun eliminarZona(id: Int): NetworkResult<Unit> =
        llamarApi(sessionManager.getServerBaseUrl()) {
            val respuesta = api.eliminarZona(id)
            if (respuesta.isSuccessful) Response.success(Unit)
            else Response.error(respuesta.code(), respuesta.errorBody() ?: "".toResponseBody(null))
        }
}
