package com.ssoma.app.data.remote

import com.ssoma.app.data.model.NoLeidasResponse
import com.ssoma.app.data.model.NotificacionesResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

interface NotificacionApiService {

    @GET("notificaciones")
    suspend fun listar(): Response<NotificacionesResponse>

    @GET("notificaciones/no-leidas")
    suspend fun contarNoLeidas(): Response<NoLeidasResponse>

    @PATCH("notificaciones/{id}/leida")
    suspend fun marcarLeida(@Path("id") id: Int): Response<NoLeidasResponse>

    @PATCH("notificaciones/leer-todas")
    suspend fun marcarTodas(): Response<NoLeidasResponse>
}
