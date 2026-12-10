package com.ssoma.app.core.notificaciones

import com.ssoma.app.core.i18n.t

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ssoma.app.MainActivity
import com.ssoma.app.R
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.data.model.NotificacionDto
import com.ssoma.app.data.repository.NotificacionRepository
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Vigila la campanita mientras la app está abierta (o minimizada):
//  - cada 15 s pregunta al servidor cuántos avisos hay sin leer (burbuja roja del menú)
//  - si llegó uno nuevo, lo muestra en la barra de notificaciones del celular con sonido
class AvisosSistema(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val repository: NotificacionRepository
) {

    private val prefs = context.getSharedPreferences("ssoma_avisos", Context.MODE_PRIVATE)
    private var scope: CoroutineScope? = null

    private val _noLeidas = MutableStateFlow(0)
    val noLeidas: StateFlow<Int> = _noLeidas.asStateFlow()

    // Se pone en true al tocar una notificación del celular: el NavGraph abre la pantalla de avisos
    private val _abrirNotificaciones = MutableStateFlow(false)
    val abrirNotificaciones: StateFlow<Boolean> = _abrirNotificaciones.asStateFlow()

    init {
        crearCanal()
    }

    fun iniciar(scope: CoroutineScope) {
        this.scope = scope
        scope.launch {
            while (isActive) {
                runCatching { revisar() }
                delay(INTERVALO_MS)
            }
        }
    }

    // Al entrar al menú o volver de la pantalla de avisos: actualizar ya, sin esperar 15 s
    fun actualizarAhora() {
        scope?.launch { runCatching { revisar() } }
    }

    fun solicitarAbrirNotificaciones() {
        _abrirNotificaciones.value = true
    }

    fun aperturaAtendida() {
        _abrirNotificaciones.value = false
    }

    // Al abrir la pantalla de avisos se quitan de la barra del celular
    fun limpiarBandeja() {
        NotificationManagerCompat.from(context).cancelAll()
    }

    fun alCerrarSesion() {
        _noLeidas.value = 0
        limpiarBandeja()
    }

    private suspend fun revisar() {
        val usuarioId = sessionManager.getUser()?.id
        if (sessionManager.getToken() == null || usuarioId == null) {
            _noLeidas.value = 0
            return
        }
        val result = repository.listar()
        if (result !is NetworkResult.Success) return // sin conexión: se mantiene el último número

        _noLeidas.value = result.data.noLeidas
        val lista = result.data.notificaciones
        val idMayor = lista.maxOfOrNull { it.id } ?: return

        val clave = "ultimo_id_$usuarioId"
        val ultimoVisto = prefs.getInt(clave, -1)
        prefs.edit().putInt(clave, maxOf(idMayor, ultimoVisto)).apply()

        // La primera vez que se revisa esta cuenta no se muestran avisos viejos de golpe
        if (ultimoVisto == -1) return

        val nuevas = lista.filter { !it.leida && it.id > ultimoVisto }.sortedBy { it.id }
        nuevas.takeLast(MAX_AVISOS_A_LA_VEZ).forEach { mostrar(it) }
    }

    private fun mostrar(n: NotificacionDto) {
        if (!tienePermiso()) return
        // Configuración: avisos apagados = solo la burbuja del menú; sin sonido = canal que solo vibra
        val preferencias = com.ssoma.app.SSOMAApp.instance.preferencias
        if (!preferencias.notificaciones.value) return
        val conSonido = preferencias.sonido.value

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_ABRIR_NOTIFICACIONES, true)
        }
        val alTocar = PendingIntent.getActivity(
            context, n.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val aviso = NotificationCompat.Builder(context, if (conSonido) CANAL_ID else CANAL_SILENCIO_ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(BluePrimary.toArgb())
            .setContentTitle(n.titulo)
            .setContentText(n.mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.mensaje))
            // Alta prioridad: en Android < 8 sale arriba de la pantalla con sonido
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(if (conSonido) NotificationCompat.DEFAULT_ALL else NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .apply { if (!conSonido) setSound(null) }
            .setAutoCancel(true)
            .setContentIntent(alTocar)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(n.id, aviso)
        } catch (_: SecurityException) {
            // Se quitó el permiso justo ahora: la burbuja roja del menú sigue funcionando
        }
    }

    fun tienePermiso(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // Android 8+: el canal define sonido e importancia. IMPORTANCE_HIGH = aparece arriba con sonido
    private fun crearCanal() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL_ID, t("Avisos de SSOMA"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Incidentes nuevos y reportes aprobados o devueltos"
            enableVibration(true)
        }
        // Segundo canal sin sonido (solo vibra): lo usa la opción "Sonido" apagada de Configuración
        val silencio = NotificationChannel(CANAL_SILENCIO_ID, "Avisos de SSOMA (sin sonido)", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Los mismos avisos, solo con vibración"
            setSound(null, null)
            enableVibration(true)
        }
        val gestor = context.getSystemService(NotificationManager::class.java)
        gestor.createNotificationChannel(canal)
        gestor.createNotificationChannel(silencio)
    }

    private companion object {
        const val CANAL_ID = "avisos_ssoma"
        const val CANAL_SILENCIO_ID = "avisos_ssoma_silencio"
        const val INTERVALO_MS = 15_000L
        const val MAX_AVISOS_A_LA_VEZ = 3
    }
}
