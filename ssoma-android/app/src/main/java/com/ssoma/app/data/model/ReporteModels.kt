package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

// Un elemento del historial (GET /reportes): inspección o incidente con lo justo para la lista
data class ReporteDto(
    @SerializedName("id") val id: Int,
    // "INSPECCION" o "INCIDENTE"
    @SerializedName("origen") val origen: String,
    // ZANJA, ESPACIO_CONFINADO, EPP, VEHICULAR o INCIDENTE
    @SerializedName("tipo") val tipo: String,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("resumen") val resumen: String?,
    @SerializedName("estado") val estado: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("obra") val obra: String?,
    @SerializedName("usuario") val usuario: String?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?,
    @SerializedName("evidencias") val evidencias: Int
)
