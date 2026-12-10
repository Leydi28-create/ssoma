package com.ssoma.app.core.offline

import android.content.Context
import com.google.gson.Gson
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

// Un reporte que se llenó sin conexión y espera ser enviado al servidor
data class ReportePendiente(
    val id: String,
    // ZANJA, EPP, VEHICULAR o INCIDENTE
    val tipo: String,
    val titulo: String,
    val resumen: String?,
    val fecha: Long,
    // Quién lo llenó: solo se envía con la sesión de esa misma persona
    val usuarioId: Int,
    // El cuerpo exacto que se mandará a la API (JSON, con fotos y firma en base64)
    val cuerpo: String,
    // Si el servidor lo rechazó (no por falta de conexión), el motivo
    val error: String? = null
)

// Resultado de guardar un formulario: llegó al servidor, quedó en el celular o falló
sealed class ResultadoEnvio<out T> {
    data class Enviado<out T>(val data: T) : ResultadoEnvio<T>()
    data object GuardadoOffline : ResultadoEnvio<Nothing>()
    data class Error(val message: String) : ResultadoEnvio<Nothing>()
}

// Cola de reportes pendientes. Cada uno es un archivo en la carpeta privada de la app,
// así sobreviven aunque se cierre la app o se apague el celular.
class ColaPendientes(context: Context, private val sessionManager: SessionManager) {

    private val carpeta = File(context.filesDir, "pendientes").apply { mkdirs() }
    private val gson = Gson()

    private val _pendientes = MutableStateFlow(leerTodos())
    // Todos los pendientes de todas las cuentas, del más nuevo al más antiguo
    val pendientes: StateFlow<List<ReportePendiente>> = _pendientes.asStateFlow()

    // Solo los de quien tiene la sesión abierta
    fun delUsuarioActual(lista: List<ReportePendiente> = _pendientes.value): List<ReportePendiente> {
        val usuarioId = sessionManager.getUser()?.id ?: return emptyList()
        return lista.filter { it.usuarioId == usuarioId }
    }

    // Intenta enviar; si no hay conexión (statusCode null) lo guarda en la cola.
    // Si el servidor responde con un error (datos inválidos, etc.) se muestra como siempre.
    suspend fun <T> enviarOEncolar(
        tipo: String,
        titulo: String,
        resumen: String?,
        fecha: Long,
        cuerpo: Any,
        // Recibe el código único del reporte (va en la cabecera X-Id-Cliente)
        enviar: suspend (idCliente: String) -> NetworkResult<T>
    ): ResultadoEnvio<T> {
        // El mismo código se usa en el primer intento y en los reintentos desde la cola:
        // si el servidor alcanzó a guardarlo antes de cortarse la conexión, no se duplica
        val idCliente = UUID.randomUUID().toString()
        return when (val result = enviar(idCliente)) {
        is NetworkResult.Success -> ResultadoEnvio.Enviado(result.data)
        is NetworkResult.Error ->
            if (result.statusCode == null) {
                agregar(
                    ReportePendiente(
                        id = idCliente,
                        tipo = tipo,
                        titulo = titulo,
                        resumen = resumen,
                        fecha = fecha,
                        usuarioId = sessionManager.getUser()?.id ?: -1,
                        cuerpo = gson.toJson(cuerpo)
                    )
                )
                ResultadoEnvio.GuardadoOffline
            } else {
                ResultadoEnvio.Error(result.message)
            }
        is NetworkResult.Loading -> ResultadoEnvio.Error("Operación incompleta")
        }
    }

    @Synchronized
    fun agregar(pendiente: ReportePendiente) {
        escribir(pendiente)
        refrescar()
    }

    @Synchronized
    fun quitar(id: String) {
        File(carpeta, "$id.json").delete()
        refrescar()
    }

    @Synchronized
    fun marcarError(id: String, mensaje: String?) {
        val actual = _pendientes.value.firstOrNull { it.id == id } ?: return
        escribir(actual.copy(error = mensaje))
        refrescar()
    }

    private fun escribir(pendiente: ReportePendiente) {
        val temporal = File(carpeta, "${pendiente.id}.tmp")
        temporal.writeText(gson.toJson(pendiente))
        temporal.renameTo(File(carpeta, "${pendiente.id}.json"))
    }

    private fun refrescar() {
        _pendientes.value = leerTodos()
    }

    private fun leerTodos(): List<ReportePendiente> =
        (carpeta.listFiles { f -> f.name.endsWith(".json") } ?: emptyArray())
            .mapNotNull { runCatching { gson.fromJson(it.readText(), ReportePendiente::class.java) }.getOrNull() }
            .sortedByDescending { it.fecha }
}
