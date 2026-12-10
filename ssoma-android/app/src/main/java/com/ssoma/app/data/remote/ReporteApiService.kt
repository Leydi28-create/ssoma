package com.ssoma.app.data.remote

import com.ssoma.app.data.model.ReporteDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface ReporteApiService {

    @GET("reportes")
    suspend fun listar(
        @Query("tipo") tipo: String? = null,
        @Query("estado") estado: String? = null,
        @Query("limite") limite: Int? = null
    ): Response<List<ReporteDto>>
}
