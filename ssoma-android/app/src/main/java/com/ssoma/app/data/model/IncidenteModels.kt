package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

// Cuerpo de POST /incidentes. fecha en ISO UTC; fotos como data URL base64 (máx. 5)
data class IncidenteRequest(
    @SerializedName("obraId") val obraId: Int,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("categoria") val categoria: String,
    @SerializedName("gravedad") val gravedad: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?,
    @SerializedName("fotos") val fotos: List<String>
)

data class IncidenteDto(
    @SerializedName("id") val id: Int,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("categoria") val categoria: String?,
    @SerializedName("gravedad") val gravedad: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("estado") val estado: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?,
    @SerializedName("obra") val obra: ObraDto?,
    @SerializedName("evidencias") val evidencias: List<EvidenciaDto>? = null,
    @SerializedName("usuario") val usuario: UsuarioResumenDto? = null,
    // Clima a la hora del incidente (lo guarda el servidor; null en incidentes antiguos)
    @SerializedName("clima") val clima: ClimaIncidenteDto? = null
)

data class ClimaIncidenteDto(
    @SerializedName("hora") val hora: String?,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("codigo") val codigo: Int?,
    @SerializedName("temperatura") val temperatura: Double?,
    @SerializedName("sensacion") val sensacion: Double?,
    @SerializedName("humedad") val humedad: Double?,
    @SerializedName("precipitacion") val precipitacion: Double?,
    @SerializedName("viento") val viento: Double?,
    @SerializedName("rafagas") val rafagas: Double?,
    @SerializedName("uv") val uv: Double?,
    @SerializedName("esDeDia") val esDeDia: Boolean?
)
