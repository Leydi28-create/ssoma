package com.ssoma.app.data.clima

import com.google.gson.annotations.SerializedName
import kotlin.math.roundToInt

// =====================================================================
// Clima de la obra (Open-Meteo: gratis y sin clave) y alertas de seguridad
// =====================================================================

/** Clima ya interpretado para la interfaz. */
data class Clima(
    val obra: String,
    val temperatura: Int,
    val sensacion: Int,
    val humedad: Int,
    val viento: Int,          // km/h
    val rafagas: Int,         // km/h
    val precipitacion: Double, // mm en la última hora
    val probLluvia: Int,      // % próxima hora
    val uv: Int,
    val codigo: Int,          // código meteorológico WMO
    val esDeDia: Boolean,
    val horas: List<HoraClima>,
    val actualizado: Long     // System.currentTimeMillis() de la consulta
)

data class HoraClima(val hora: String, val temperatura: Int, val codigo: Int, val esDeDia: Boolean)

/** Tipo de aviso: define color e ícono en la tarjeta. Ordenados del más grave al más leve. */
enum class TipoAlerta { TORMENTA, VIENTO, CALOR, UV, LLUVIA }

/** Título y texto en español: la interfaz los pasa por t() para traducirlos. */
data class AlertaClima(val tipo: TipoAlerta, val titulo: String, val texto: String)

/** Grupo de estado del cielo a partir del código WMO. */
enum class Cielo { DESPEJADO, PARCIAL, NUBLADO, NIEBLA, LLOVIZNA, LLUVIA, NIEVE, TORMENTA }

fun cieloDe(codigo: Int): Cielo = when (codigo) {
    0, 1 -> Cielo.DESPEJADO
    2 -> Cielo.PARCIAL
    3 -> Cielo.NUBLADO
    45, 48 -> Cielo.NIEBLA
    in 51..57 -> Cielo.LLOVIZNA
    in 61..67, in 80..82 -> Cielo.LLUVIA
    in 71..77, 85, 86 -> Cielo.NIEVE
    in 95..99 -> Cielo.TORMENTA
    else -> Cielo.NUBLADO
}

/** Descripción corta en español (se traduce con t()). */
fun descripcionDe(codigo: Int, esDeDia: Boolean): String = when (codigo) {
    0 -> if (esDeDia) "Soleado" else "Despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Neblina"
    51 -> "Llovizna ligera"
    53, 55 -> "Llovizna"
    56, 57 -> "Llovizna helada"
    61 -> "Lluvia ligera"
    63 -> "Lluvia"
    65 -> "Lluvia intensa"
    66, 67 -> "Lluvia helada"
    in 71..77 -> "Nieve"
    80, 81 -> "Chubascos"
    82 -> "Chubascos fuertes"
    85, 86 -> "Chubascos de nieve"
    95 -> "Tormenta eléctrica"
    96, 99 -> "Tormenta con granizo"
    else -> "Nublado"
}

// Umbrales de seguridad (referencia práctica para obra)
const val VIENTO_ALERTA_KMH = 40
const val RAFAGA_ALERTA_KMH = 50
const val UV_MUY_ALTO = 8
const val UV_EXTREMO = 11
const val SENSACION_CALOR = 32

/**
 * Reglas de seguridad según el clima. Solo devuelve avisos cuando hace falta,
 * del más grave al más leve.
 */
fun alertasDe(c: Clima): List<AlertaClima> {
    val alertas = mutableListOf<AlertaClima>()
    val cielo = cieloDe(c.codigo)

    if (cielo == Cielo.TORMENTA) {
        alertas += AlertaClima(
            TipoAlerta.TORMENTA,
            "Tormenta eléctrica",
            "Detén los trabajos en exteriores y aléjate de estructuras metálicas y equipos altos."
        )
    }
    if (c.rafagas >= RAFAGA_ALERTA_KMH || c.viento >= VIENTO_ALERTA_KMH) {
        val valor = maxOf(c.rafagas, c.viento)
        alertas += AlertaClima(
            TipoAlerta.VIENTO,
            "Ráfagas de $valor km/h",
            "Suspender trabajos en altura e izaje con grúa hasta que baje el viento."
        )
    }
    if (c.sensacion >= SENSACION_CALOR) {
        alertas += AlertaClima(
            TipoAlerta.CALOR,
            "Calor intenso (${c.sensacion}°)",
            "Pausas de hidratación y sombra: riesgo de golpe de calor."
        )
    }
    if (c.uv >= UV_MUY_ALTO) {
        val titulo = if (c.uv >= UV_EXTREMO) "Radiación UV extrema (${c.uv})" else "Radiación UV muy alta (${c.uv})"
        alertas += AlertaClima(TipoAlerta.UV, titulo, "Bloqueador, cubrenuca y lentes. Hidratación cada hora.")
    }
    if (cielo == Cielo.LLOVIZNA || cielo == Cielo.LLUVIA || c.precipitacion >= 0.2) {
        val titulo = if (cielo == Cielo.LLOVIZNA) "Llovizna: superficies resbaladizas" else "Lluvia: superficies resbaladizas"
        alertas += AlertaClima(
            TipoAlerta.LLUVIA,
            titulo,
            "Revisa taludes y entibado de las zanjas antes de ingresar. Usa calzado antideslizante."
        )
    }
    return alertas
}

// ---------------------------------------------------------------------
// Respuesta de Open-Meteo (solo los campos que se usan)
// ---------------------------------------------------------------------
data class OpenMeteoRespuesta(
    @SerializedName("current") val actual: OpenMeteoActual?,
    @SerializedName("hourly") val horas: OpenMeteoHoras?
)

data class OpenMeteoActual(
    @SerializedName("time") val hora: String?,
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("apparent_temperature") val sensacion: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Double?,
    @SerializedName("precipitation") val precipitacion: Double?,
    @SerializedName("weather_code") val codigo: Int?,
    @SerializedName("wind_speed_10m") val viento: Double?,
    @SerializedName("wind_gusts_10m") val rafagas: Double?,
    @SerializedName("uv_index") val uv: Double?,
    @SerializedName("is_day") val esDeDia: Int?
)

data class OpenMeteoHoras(
    @SerializedName("time") val hora: List<String>?,
    @SerializedName("temperature_2m") val temperatura: List<Double?>?,
    @SerializedName("weather_code") val codigo: List<Int?>?,
    @SerializedName("precipitation_probability") val probLluvia: List<Int?>?,
    @SerializedName("is_day") val esDeDia: List<Int?>?
)

/** Convierte la respuesta cruda en [Clima]; null si falta lo esencial. */
fun OpenMeteoRespuesta.aClima(obra: String, ahora: Long): Clima? {
    val a = actual ?: return null
    val temperatura = a.temperatura ?: return null
    val h = horas
    val tiempos = h?.hora.orEmpty()
    // Próximas horas a partir de la hora actual ("2026-12-08T21:45" -> "2026-12-08T21")
    val horaActual = a.hora?.take(13)
    val inicio = tiempos.indexOfFirst { it.take(13) > (horaActual ?: "") }.let { if (it < 0) 0 else it }
    val proximas = (inicio until minOf(inicio + 5, tiempos.size)).mapNotNull { i ->
        val temp = h?.temperatura?.getOrNull(i) ?: return@mapNotNull null
        HoraClima(
            hora = tiempos[i].substringAfter('T').take(2) + "h",
            temperatura = temp.roundToInt(),
            codigo = h.codigo?.getOrNull(i) ?: 3,
            esDeDia = (h.esDeDia?.getOrNull(i) ?: 1) == 1
        )
    }
    return Clima(
        obra = obra,
        temperatura = temperatura.roundToInt(),
        sensacion = (a.sensacion ?: temperatura).roundToInt(),
        humedad = (a.humedad ?: 0.0).roundToInt(),
        viento = (a.viento ?: 0.0).roundToInt(),
        rafagas = (a.rafagas ?: a.viento ?: 0.0).roundToInt(),
        precipitacion = a.precipitacion ?: 0.0,
        probLluvia = h?.probLluvia?.getOrNull(inicio) ?: 0,
        uv = (a.uv ?: 0.0).roundToInt(),
        codigo = a.codigo ?: 3,
        esDeDia = (a.esDeDia ?: 1) == 1,
        horas = proximas,
        actualizado = ahora
    )
}
