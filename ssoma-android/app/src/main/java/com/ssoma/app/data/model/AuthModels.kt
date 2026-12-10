package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class RegisterRequest(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class AuthResponse(
    @SerializedName("token") val token: String,
    @SerializedName("usuario") val usuario: UsuarioDto
)

data class UsuarioDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("email") val email: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("activo") val activo: Boolean = true,
    @SerializedName("creadoEn") val creadoEn: String? = null
)

// Respuesta de GET /auth/perfil. token solo viene si un admin cambió el rol (token con el rol nuevo)
data class PerfilDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("email") val email: String,
    @SerializedName("rol") val rol: String,
    @SerializedName("activo") val activo: Boolean = true,
    @SerializedName("creadoEn") val creadoEn: String? = null,
    @SerializedName("estadisticas") val estadisticas: EstadisticasDto,
    @SerializedName("token") val token: String? = null
) {
    fun aUsuario() = UsuarioDto(id, nombre, email, rol, activo, creadoEn)
}

data class EstadisticasDto(
    @SerializedName("total") val total: Int,
    @SerializedName("enRevision") val enRevision: Int,
    // ZANJA, ESPACIO_CONFINADO, EPP, VEHICULAR, INCIDENTE -> cantidad
    @SerializedName("porTipo") val porTipo: Map<String, Int>,
    @SerializedName("ultimoReporte") val ultimoReporte: String?
)

data class ActualizarPerfilRequest(
    @SerializedName("nombre") val nombre: String
)

data class CambiarPasswordRequest(
    @SerializedName("actual") val actual: String,
    @SerializedName("nueva") val nueva: String
)

data class MensajeDto(
    @SerializedName("mensaje") val mensaje: String?
)

data class ErrorResponse(
    @SerializedName("error") val error: String?
)
