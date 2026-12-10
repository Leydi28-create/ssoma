package com.ssoma.app.data.remote

import com.ssoma.app.data.model.EstadoRequest
import com.ssoma.app.data.model.IncidenteDto
import com.ssoma.app.data.model.IncidenteRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface IncidenteApiService {

    @GET("incidentes/categorias")
    suspend fun getCategorias(): Response<List<String>>

    // X-Id-Cliente: código único del reporte para que un reintento no lo duplique en el servidor
    @POST("incidentes")
    suspend fun crear(
        @Header("X-Id-Cliente") idCliente: String? = null,
        @Body request: IncidenteRequest
    ): Response<IncidenteDto>

    @GET("incidentes")
    suspend fun listar(
        @Query("estado") estado: String? = null,
        @Query("tipo") tipo: String? = null,
        @Query("gravedad") gravedad: String? = null
    ): Response<List<IncidenteDto>>

    @GET("incidentes/{id}")
    suspend fun obtener(
        @Path("id") id: Int
    ): Response<IncidenteDto>

    @PATCH("incidentes/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: Int,
        @Body request: EstadoRequest
    ): Response<IncidenteDto>
}
