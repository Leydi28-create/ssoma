package com.ssoma.app.data.model

import com.google.gson.annotations.SerializedName

data class ObraDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("ubicacion") val ubicacion: String?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?
)

data class ChecklistItemDto(
    @SerializedName("item") val item: String,
    @SerializedName("cumple") val cumple: Boolean
)

// Nombre de quien registró el reporte (viene dentro del detalle)
data class UsuarioResumenDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String
)

// Cuerpo de PATCH /inspecciones/:id/estado y /incidentes/:id/estado
data class EstadoRequest(
    @SerializedName("estado") val estado: String
)

data class EvidenciaDto(
    @SerializedName("id") val id: Int,
    @SerializedName("url") val url: String
)

// Cuerpo de POST /inspecciones/zanjas. firma y foto van como data URL base64.
data class ZanjaRequest(
    @SerializedName("obraId") val obraId: Int,
    @SerializedName("profundidad") val profundidad: Double,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lng") val lng: Double,
    @SerializedName("checklist") val checklist: List<ChecklistItemDto>,
    @SerializedName("firma") val firma: String,
    @SerializedName("foto") val foto: String?,
    @SerializedName("observaciones") val observaciones: String?
)

// Cuerpo de POST /inspecciones/epp. La foto de evidencia es obligatoria.
data class EppRequest(
    @SerializedName("trabajadorId") val trabajadorId: Int,
    @SerializedName("checklist") val checklist: List<ChecklistItemDto>,
    @SerializedName("foto") val foto: String,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?
)

// Cuerpo de POST /inspecciones/vehicular. trabajadorId es el vigía; checklist son los desvíos
// (cumple = verificado) y fotos las imágenes de la señalización (1 a 5).
data class VehicularRequest(
    @SerializedName("trabajadorId") val trabajadorId: Int,
    @SerializedName("checklist") val checklist: List<ChecklistItemDto>,
    @SerializedName("fotos") val fotos: List<String>,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?
)

data class TrabajadorDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("area") val area: String?,
    @SerializedName("codigoQr") val codigoQr: String? = null
)

data class MedicionGasDto(
    @SerializedName("h2s") val h2s: Double,
    @SerializedName("o2") val o2: Double,
    @SerializedName("lel") val lel: Double,
    @SerializedName("horaIngreso") val horaIngreso: String,
    @SerializedName("horaSalida") val horaSalida: String?
)

// Cuerpo de POST /inspecciones/espacios-confinados
data class EspacioConfinadoRequest(
    @SerializedName("trabajadorId") val trabajadorId: Int,
    @SerializedName("h2s") val h2s: Double,
    @SerializedName("o2") val o2: Double,
    @SerializedName("lel") val lel: Double,
    @SerializedName("lugar") val lugar: String,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?
)

data class InspeccionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("estado") val estado: String,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lng") val lng: Double?,
    @SerializedName("observaciones") val observaciones: String?,
    @SerializedName("creadoEn") val creadoEn: String,
    @SerializedName("obra") val obra: ObraDto?,
    // Datos propios de cada tipo: { profundidad } en zanjas, { lugar } en espacios confinados
    @SerializedName("datos") val datos: Map<String, Any?>? = null,
    @SerializedName("checklist") val checklist: List<ChecklistItemDto>? = null,
    @SerializedName("evidencias") val evidencias: List<EvidenciaDto>? = null,
    @SerializedName("trabajador") val trabajador: TrabajadorDto? = null,
    @SerializedName("medicionGas") val medicionGas: MedicionGasDto? = null,
    // Solo viene en el detalle (zanjas): data URL base64 de la firma del supervisor
    @SerializedName("firma") val firma: String? = null,
    @SerializedName("usuario") val usuario: UsuarioResumenDto? = null
)
