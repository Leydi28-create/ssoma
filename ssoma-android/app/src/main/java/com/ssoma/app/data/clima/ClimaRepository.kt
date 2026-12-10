package com.ssoma.app.data.clima

import com.google.gson.Gson
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.repository.MapaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Lo que muestra la tarjeta: el último clima conocido y si se está cargando. */
data class EstadoClima(
    val clima: Clima? = null,
    val cargando: Boolean = false,
    val sinDatos: Boolean = false   // nunca se pudo obtener (sin conexión desde el inicio)
)

/**
 * Clima de la obra con Open-Meteo (gratis, sin clave ni registro).
 * La ubicación sale de la obra registrada en el sistema (GET /mapa); si la obra
 * no tiene coordenadas se usa Lima. Se consulta como máximo cada 15 minutos.
 */
class ClimaRepository(private val mapaRepository: MapaRepository) {

    private val _estado = MutableStateFlow(EstadoClima())
    val estado: StateFlow<EstadoClima> = _estado.asStateFlow()

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()
    private val candado = Mutex()

    // Ubicación de la obra: se pide una vez por sesión
    private var ubicacion: Triple<Double, Double, String>? = null

    suspend fun actualizar(forzar: Boolean = false) = candado.withLock {
        val ultimo = _estado.value.clima
        if (!forzar && ultimo != null && System.currentTimeMillis() - ultimo.actualizado < CADA_MS) return@withLock

        _estado.value = _estado.value.copy(cargando = true)
        val nuevo = runCatching { consultar() }.getOrNull()
        _estado.value = when {
            nuevo != null -> EstadoClima(clima = nuevo)
            ultimo != null -> EstadoClima(clima = ultimo)   // sin señal: se mantiene el último dato
            else -> EstadoClima(sinDatos = true)
        }
    }

    /** Al cerrar sesión: la próxima cuenta puede ser de otra obra. */
    fun limpiar() {
        ubicacion = null
        _estado.value = EstadoClima()
    }

    private suspend fun consultar(): Clima? {
        val (lat, lng, nombre) = ubicacionObra()
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lng" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation," +
            "weather_code,wind_speed_10m,wind_gusts_10m,uv_index,is_day" +
            "&hourly=temperature_2m,weather_code,precipitation_probability,is_day" +
            "&forecast_hours=8&timezone=auto"
        val cuerpo = withContext(Dispatchers.IO) {
            cliente.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (!r.isSuccessful) null else r.body?.string()
            }
        } ?: return null
        return gson.fromJson(cuerpo, OpenMeteoRespuesta::class.java).aClima(nombre, System.currentTimeMillis())
    }

    private suspend fun ubicacionObra(): Triple<Double, Double, String> {
        ubicacion?.let { return it }
        val obra = (mapaRepository.obtener() as? NetworkResult.Success)?.data?.obra
        val lat = obra?.lat
        val lng = obra?.lng
        val resultado = if (lat != null && lng != null) {
            Triple(lat, lng, obra.nombre)
        } else {
            Triple(LIMA_LAT, LIMA_LNG, obra?.nombre ?: "Lima")
        }
        // Solo se recuerda si vino del servidor; si falló, se reintenta la próxima vez
        if (obra != null) ubicacion = resultado
        return resultado
    }

    private companion object {
        const val CADA_MS = 15 * 60 * 1000L
        const val LIMA_LAT = -12.0464
        const val LIMA_LNG = -77.0428
    }
}
