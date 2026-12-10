package com.ssoma.app.core.offline

import com.ssoma.app.core.i18n.t

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.google.gson.Gson
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.data.model.EppRequest
import com.ssoma.app.data.model.IncidenteRequest
import com.ssoma.app.data.model.VehicularRequest
import com.ssoma.app.data.model.ZanjaRequest
import com.ssoma.app.data.repository.IncidenteRepository
import com.ssoma.app.data.repository.InspeccionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Trabaja en segundo plano mientras la app está abierta:
//  - cada 15 s intenta enviar los reportes pendientes (se suben solos al volver la conexión)
//  - cada 5 min actualiza la copia local de obras, trabajadores y categorías
class Sincronizador(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val cola: ColaPendientes,
    private val inspeccionRepository: InspeccionRepository,
    private val incidenteRepository: IncidenteRepository
) {

    private val gson = Gson()
    // Evita que el ciclo automático y el botón "Enviar ahora" manden lo mismo dos veces
    private val candado = Mutex()
    private var ultimaActualizacionListas = 0L

    private val _enviando = MutableStateFlow(false)
    val enviando: StateFlow<Boolean> = _enviando.asStateFlow()

    private var scope: CoroutineScope? = null

    fun iniciar(scope: CoroutineScope) {
        this.scope = scope
        scope.launch {
            while (isActive) {
                runCatching { ciclo() }
                delay(INTERVALO_ENVIO_MS)
            }
        }
    }

    // Para el botón "Enviar ahora": también reintenta los que el servidor había rechazado
    // Corre en el scope de la app: si la persona sale de la pantalla, el envío no se corta
    fun enviarAhora() {
        scope?.launch { enviarPendientes(reintentarRechazados = true, avisarSinConexion = true) }
    }

    // Al iniciar sesión: descargar las listas cuanto antes
    fun actualizarListasPronto() {
        ultimaActualizacionListas = 0L
    }

    private suspend fun ciclo() {
        if (sessionManager.getToken() == null) return
        if (cola.delUsuarioActual().any { it.error == null }) {
            enviarPendientes(reintentarRechazados = false, avisarSinConexion = false)
        }
        val ahora = System.currentTimeMillis()
        if (ahora - ultimaActualizacionListas > INTERVALO_LISTAS_MS) {
            val okObras = inspeccionRepository.actualizarCopiaLocal()
            val okCategorias = incidenteRepository.actualizarCopiaLocal()
            if (okObras && okCategorias) ultimaActualizacionListas = ahora
        }
    }

    private suspend fun enviarPendientes(reintentarRechazados: Boolean, avisarSinConexion: Boolean) {
        candado.withLock {
            val lista = cola.delUsuarioActual().filter { reintentarRechazados || it.error == null }
            if (lista.isEmpty()) return
            _enviando.value = true
            var enviados = 0
            var sinConexion = false
            // Del más antiguo al más nuevo, en el orden en que se llenaron
            for (pendiente in lista.sortedBy { it.fecha }) {
                when (val result = enviar(pendiente)) {
                    is NetworkResult.Success -> {
                        cola.quitar(pendiente.id)
                        enviados++
                    }
                    is NetworkResult.Error -> {
                        // Sin conexión o sesión vencida: se deja todo para el siguiente intento
                        if (result.statusCode == null || result.statusCode == 401) {
                            sinConexion = result.statusCode == null
                            break
                        }
                        // El servidor lo rechazó (p. ej. trabajador dado de baja): queda marcado
                        // para que la persona lo revise, sin bloquear a los demás
                        cola.marcarError(pendiente.id, result.message)
                    }
                    is NetworkResult.Loading -> Unit
                }
            }
            _enviando.value = false

            when {
                enviados > 0 -> avisar(
                    if (enviados == 1) t("✓ 1 reporte pendiente se envió al servidor")
                    else t("✓ $enviados reportes pendientes se enviaron al servidor")
                )
                sinConexion && avisarSinConexion -> avisar("Todavía no hay conexión con el servidor. Se enviarán solos al volver.")
            }
        }
    }

    private suspend fun enviar(p: ReportePendiente): NetworkResult<Any> = when (p.tipo) {
        "ZANJA" -> inspeccionRepository.crearZanja(gson.fromJson(p.cuerpo, ZanjaRequest::class.java), p.id)
        "EPP" -> inspeccionRepository.crearEpp(gson.fromJson(p.cuerpo, EppRequest::class.java), p.id)
        "VEHICULAR" -> inspeccionRepository.crearVehicular(gson.fromJson(p.cuerpo, VehicularRequest::class.java), p.id)
        "INCIDENTE" -> incidenteRepository.crear(gson.fromJson(p.cuerpo, IncidenteRequest::class.java), p.id)
        else -> NetworkResult.Error(t("Tipo de reporte desconocido: ${p.tipo}"), 400)
    }

    private fun avisar(mensaje: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val INTERVALO_ENVIO_MS = 15_000L
        const val INTERVALO_LISTAS_MS = 5 * 60_000L
    }
}
