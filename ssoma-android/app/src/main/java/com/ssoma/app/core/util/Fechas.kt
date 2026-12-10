package com.ssoma.app.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// minSdk 24 no trae java.time, por eso se usa SimpleDateFormat
object Fechas {

    private val LOCALE_PE = Locale("es", "PE")

    // "2026-11-03T06:20:12.621Z" (formato que devuelve la API) -> milisegundos
    fun parseIso(valor: String?): Long? {
        if (valor.isNullOrBlank()) return null
        val formatos = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (patron in formatos) {
            val formato = SimpleDateFormat(patron, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            runCatching { return formato.parse(valor)?.time }
        }
        return null
    }

    // milisegundos -> "2026-11-03T06:20:12.621Z" (formato que espera la API)
    fun aIso(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(millis))

    // 08:15 a. m.
    fun hora(millis: Long): String = SimpleDateFormat("hh:mm a", LOCALE_PE).format(Date(millis))

    // 26/09/2025 08:15 a. m.
    fun fechaHora(millis: Long): String = SimpleDateFormat("dd/MM/yyyy hh:mm a", LOCALE_PE).format(Date(millis))

    // 00:32:15
    fun duracion(millis: Long): String {
        val segundos = (millis / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d:%02d", segundos / 3600, (segundos % 3600) / 60, segundos % 60)
    }
}
