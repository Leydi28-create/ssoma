package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

// Respuesta de GET /mapa: todo lo que se dibuja en el mapa de una obra
data class MapaDto(
    @SerializedName("obra") val obra: ObraDto,
    @SerializedName("personal") val personal: List<PersonalMapaDto>,
    @SerializedName("incidentes") val incidentes: List<IncidenteMapaDto>,
    @SerializedName("zonas") val zonas: List<ZonaMapaDto>
)

// Última posición conocida de un trabajador (de sus inspecciones de las últimas 12 h)
data class PersonalMapaDto(
    @SerializedName("trabajadorId") val trabajadorId: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("area") val area: String?,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("ultimaVez") val ultimaVez: String,
    @SerializedName("actividad") val actividad: String,
    @SerializedName("dentroConfinado") val dentroConfinado: Boolean
)

data class IncidenteMapaDto(
    @SerializedName("id") val id: Int,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("categoria") val categoria: String?,
    @SerializedName("gravedad") val gravedad: String,
    @SerializedName("estado") val estado: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double
)

// Círculo en el mapa. tipo = RIESGO (naranja) o SEGURA (verde); radio en metros
data class ZonaMapaDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("radio") val radio: Double
)

// Cuerpo de POST /mapa/zonas
data class ZonaRequest(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("radio") val radio: Double,
    @SerializedName("obraId") val obraId: Int?
)
