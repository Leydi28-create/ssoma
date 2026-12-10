package com.ssoma.app.data.repository

import com.google.gson.reflect.TypeToken
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.offline.AlmacenLocal
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.data.model.ReporteDto

// Lista del historial; desdeCopiaLocal = true si no hubo conexión y se muestra la última guardada
data class ListaReportes(val reportes: List<ReporteDto>, val desdeCopiaLocal: Boolean)

class ReporteRepository(
    private val sessionManager: SessionManager,
    private val almacen: AlmacenLocal
) {

    // Se obtiene en cada llamada porque Retrofit se reconstruye si cambia la URL del servidor
    private val api get() = ApiClient.reporteApiService

    // tipo = null trae todos
    suspend fun listar(tipo: String? = null): NetworkResult<ListaReportes> {
        val clave = "reportes_${tipo ?: "TODOS"}"
        return when (val result = llamarApi(sessionManager.getServerBaseUrl()) { api.listar(tipo = tipo, limite = 100) }) {
            is NetworkResult.Success -> {
                almacen.guardar(clave, result.data)
                NetworkResult.Success(ListaReportes(result.data, desdeCopiaLocal = false))
            }
            is NetworkResult.Error -> {
                val guardados = if (result.statusCode == null) almacen.leer<List<ReporteDto>>(clave, TIPO_REPORTES) else null
                if (guardados != null) NetworkResult.Success(ListaReportes(guardados, desdeCopiaLocal = true)) else result
            }
            is NetworkResult.Loading -> result
        }
    }

    private companion object {
        val TIPO_REPORTES = object : TypeToken<List<ReporteDto>>() {}.type
    }
}
