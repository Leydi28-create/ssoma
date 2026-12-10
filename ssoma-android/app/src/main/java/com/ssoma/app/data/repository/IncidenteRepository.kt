package com.ssoma.app.data.repository

import com.ssoma.app.core.i18n.t

import com.google.gson.reflect.TypeToken
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.offline.AlmacenLocal
import com.ssoma.app.core.offline.ColaPendientes
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.data.model.EstadoRequest
import com.ssoma.app.data.model.IncidenteDto
import com.ssoma.app.data.model.IncidenteRequest
import retrofit2.Response

class IncidenteRepository(
    private val sessionManager: SessionManager,
    private val almacen: AlmacenLocal,
    private val cola: ColaPendientes
) {

    // Se obtiene en cada llamada porque Retrofit se reconstruye si cambia la URL del servidor
    private val api get() = ApiClient.incidenteApiService

    // Con conexión trae las categorías y guarda una copia; sin conexión usa esa copia
    suspend fun getCategorias(): NetworkResult<List<String>> {
        val result = request { api.getCategorias() }
        if (result is NetworkResult.Success) almacen.guardar(CLAVE_CATEGORIAS, result.data)
        if (result is NetworkResult.Error && result.statusCode == null) {
            almacen.leer<List<String>>(CLAVE_CATEGORIAS, TIPO_CATEGORIAS)?.let { return NetworkResult.Success(it) }
        }
        return result
    }

    suspend fun actualizarCopiaLocal(): Boolean {
        val result = request { api.getCategorias() }
        if (result is NetworkResult.Success) almacen.guardar(CLAVE_CATEGORIAS, result.data)
        return result is NetworkResult.Success
    }

    suspend fun crear(request: IncidenteRequest, idCliente: String? = null): NetworkResult<IncidenteDto> =
        request { api.crear(idCliente = idCliente, request = request) }

    // Si no hay conexión, el incidente queda guardado en el celular y se envía después
    suspend fun crearOEncolar(request: IncidenteRequest): ResultadoEnvio<IncidenteDto> {
        val titulo = if (request.tipo == "CASI_ACCIDENTE") "Incidente: casi accidente" else t("Incidente: accidente")
        val gravedad = mapOf("LEVE" to "Leve", "MODERADO" to "Moderado", "SEVERO" to "Severo")[request.gravedad]
        val resumen = listOfNotNull(request.categoria, gravedad).joinToString(" · ")
        val fecha = Fechas.parseIso(request.fecha) ?: System.currentTimeMillis()
        return cola.enviarOEncolar("INCIDENTE", titulo, resumen, fecha, request) { id -> crear(request, id) }
    }

    suspend fun obtener(id: Int): NetworkResult<IncidenteDto> = request { api.obtener(id) }

    suspend fun cambiarEstado(id: Int, estado: String): NetworkResult<IncidenteDto> =
        request { api.cambiarEstado(id, EstadoRequest(estado)) }

    private suspend fun <T> request(block: suspend () -> Response<T>): NetworkResult<T> =
        llamarApi(sessionManager.getServerBaseUrl(), block)

    private companion object {
        const val CLAVE_CATEGORIAS = "categorias"
        val TIPO_CATEGORIAS = object : TypeToken<List<String>>() {}.type
    }
}
