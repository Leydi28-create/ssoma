package com.ssoma.app.data.remote

import com.ssoma.app.data.model.MapaDto
import com.ssoma.app.data.model.ZonaMapaDto
import com.ssoma.app.data.model.ZonaRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MapaApiService {

    @GET("mapa")
    suspend fun obtener(
        @Query("obraId") obraId: Int? = null
    ): Response<MapaDto>

    @POST("mapa/zonas")
    suspend fun crearZona(
        @Body request: ZonaRequest
    ): Response<ZonaMapaDto>

    // 204 sin cuerpo
    @DELETE("mapa/zonas/{id}")
    suspend fun eliminarZona(
        @Path("id") id: Int
    ): Response<Unit>
}
