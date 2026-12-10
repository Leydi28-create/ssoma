package com.ssoma.app.core.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Idioma de la app (español / inglés).
 *
 * Los textos del código están en español y se pasan por [t]. Si el idioma activo es inglés,
 * [t] devuelve la traducción de [Traducciones]; si no hay traducción, devuelve el texto tal cual
 * (así los datos que vienen del servidor, como nombres o descripciones, se muestran sin cambios).
 *
 * [idioma] es un estado de Compose: al cambiarlo, toda pantalla que use t() se vuelve a dibujar.
 */
object I18n {
    const val ES = "es"
    const val EN = "en"

    var idioma by mutableStateOf(ES)

    val locale: Locale
        get() = if (idioma == EN) Locale.ENGLISH else Locale("es", "PE")

    private val patrones: List<Pair<Regex, String>> by lazy {
        Traducciones.patronesEn.map { (patron, reemplazo) ->
            Regex(patron, setOf(RegexOption.DOT_MATCHES_ALL)) to reemplazo
        }
    }

    fun traducir(texto: String): String {
        if (idioma != EN || texto.isEmpty()) return texto
        Traducciones.exactasEn[texto]?.let { return it }
        for ((regex, reemplazo) in patrones) {
            val m = regex.matchEntire(texto) ?: continue
            var r = reemplazo
            // Los valores variables también se traducen si son frases conocidas (p. ej. "Leve")
            m.groupValues.drop(1).forEachIndexed { i, valor ->
                r = r.replace("{${i + 1}}", traducir(valor))
            }
            return r
        }
        return texto
    }
}

/** Traduce un texto visible al idioma activo. */
fun t(texto: String): String = I18n.traducir(texto)
