package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

// Un aviso de la campanita (GET /notificaciones)
data class NotificacionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("titulo") val titulo: String,
    @SerializedName("mensaje") val mensaje: String,
    // "INSPECCION" o "INCIDENTE": a qué reporte lleva al tocarla (null = sin enlace)
    @SerializedName("origen") val origen: String?,
    @SerializedName("refId") val refId: Int?,
    @SerializedName("leida") val leida: Boolean,
    @SerializedName("creadoEn") val creadoEn: String
)

data class NotificacionesResponse(
    @SerializedName("noLeidas") val noLeidas: Int,
    @SerializedName("notificaciones") val notificaciones: List<NotificacionDto>
)

// Respuesta de no-leidas, leida y leer-todas: solo el número para la burbuja roja
data class NoLeidasResponse(
    @SerializedName("noLeidas") val noLeidas: Int
)
