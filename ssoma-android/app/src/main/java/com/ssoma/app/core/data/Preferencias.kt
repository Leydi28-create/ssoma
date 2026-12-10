package com.ssoma.app.core.data

import android.content.Context
import com.ssoma.app.core.i18n.I18n
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferencias del usuario en este celular (pantalla Configuración).
 * Se guardan aparte de la sesión, así que no se pierden al cerrar sesión.
 */
class Preferencias(context: Context) {

    private val prefs = context.getSharedPreferences("ssoma_preferencias", Context.MODE_PRIVATE)

    private val _modoOscuro = MutableStateFlow(prefs.getBoolean(KEY_OSCURO, false))
    val modoOscuro: StateFlow<Boolean> = _modoOscuro.asStateFlow()

    private val _confirmarSalir = MutableStateFlow(prefs.getBoolean(KEY_CONFIRMAR_SALIR, false))
    val confirmarSalir: StateFlow<Boolean> = _confirmarSalir.asStateFlow()

    private val _notificaciones = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICACIONES, true))
    val notificaciones: StateFlow<Boolean> = _notificaciones.asStateFlow()

    private val _sonido = MutableStateFlow(prefs.getBoolean(KEY_SONIDO, true))
    val sonido: StateFlow<Boolean> = _sonido.asStateFlow()

    private val _idioma = MutableStateFlow(prefs.getString(KEY_IDIOMA, I18n.ES) ?: I18n.ES)
    val idioma: StateFlow<String> = _idioma.asStateFlow()

    init {
        // El idioma se aplica antes de dibujar la primera pantalla
        I18n.idioma = _idioma.value
    }

    fun setModoOscuro(valor: Boolean) {
        prefs.edit().putBoolean(KEY_OSCURO, valor).apply()
        _modoOscuro.value = valor
    }

    fun setConfirmarSalir(valor: Boolean) {
        prefs.edit().putBoolean(KEY_CONFIRMAR_SALIR, valor).apply()
        _confirmarSalir.value = valor
    }

    fun setNotificaciones(valor: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICACIONES, valor).apply()
        _notificaciones.value = valor
    }

    fun setSonido(valor: Boolean) {
        prefs.edit().putBoolean(KEY_SONIDO, valor).apply()
        _sonido.value = valor
    }

    fun setIdioma(valor: String) {
        prefs.edit().putString(KEY_IDIOMA, valor).apply()
        _idioma.value = valor
        I18n.idioma = valor
    }

    private companion object {
        const val KEY_OSCURO = "modo_oscuro"
        const val KEY_CONFIRMAR_SALIR = "confirmar_salir"
        const val KEY_NOTIFICACIONES = "notificaciones"
        const val KEY_SONIDO = "sonido"
        const val KEY_IDIOMA = "idioma"
    }
}
