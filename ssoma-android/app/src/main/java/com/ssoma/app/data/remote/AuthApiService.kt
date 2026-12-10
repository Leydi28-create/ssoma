package com.ssoma.app.data.remote

import com.ssoma.app.data.model.ActualizarPerfilRequest
import com.ssoma.app.data.model.AuthResponse
import com.ssoma.app.data.model.CambiarPasswordRequest
import com.ssoma.app.data.model.MensajeDto
import com.ssoma.app.data.model.PerfilDto
import com.ssoma.app.data.model.LoginRequest
import com.ssoma.app.data.model.RegisterRequest
import com.ssoma.app.data.model.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApiService {

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<AuthResponse>

    @GET("auth/perfil")
    suspend fun getPerfil(): Response<PerfilDto>

    @PATCH("auth/perfil")
    suspend fun actualizarPerfil(
        @Body request: ActualizarPerfilRequest
    ): Response<UsuarioDto>

    @PATCH("auth/password")
    suspend fun cambiarPassword(
        @Body request: CambiarPasswordRequest
    ): Response<MensajeDto>
}
