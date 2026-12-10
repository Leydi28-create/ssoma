package com.ssoma.app.core.network

import com.ssoma.app.core.i18n.t

import com.google.gson.Gson
import com.ssoma.app.data.model.ErrorResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

// Extrae el mensaje { "error": "..." } que devuelve la API SSOMA
fun <T> parseErrorMessage(response: Response<T>): String {
    return try {
        val errorBody = response.errorBody()?.string()
        if (!errorBody.isNullOrBlank()) {
            val parsed = Gson().fromJson(errorBody, ErrorResponse::class.java)
            parsed?.error ?: t("Error ${response.code()}: ${response.message()}")
        } else {
            "Error en la solicitud (${response.code()})"
        }
    } catch (_: Exception) {
        "Ocurrió un error inesperado (${response.code()})"
    }
}

// Mensaje cuando la petición ni siquiera llega al servidor (sin red, servidor apagado, túnel USB caído...)
fun mensajeErrorConexion(e: Exception, baseUrl: String): String {
    val pista = when {
        baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1") ->
            "Revisa que el cable USB esté conectado, que hayas ejecutado \"adb reverse tcp:3000 tcp:3000\" y que el servidor esté encendido."
        // Servidor en internet (Railway): el problema casi siempre es la señal del celular
        baseUrl.startsWith("https://") ->
            "Revisa tu conexión a internet (datos o Wi-Fi) e inténtalo de nuevo. Si no hay señal, guarda el reporte: se enviará solo."
        else ->
            "Revisa que el celular y la PC estén en la misma red Wi-Fi y que el servidor esté encendido."
    }
    val detalle = e.localizedMessage ?: t("Servidor inalcanzable")
    return "No se pudo conectar con $baseUrl. $pista\n($detalle)"
}

// Ejecuta una llamada de Retrofit en segundo plano y convierte éxito, error HTTP o falta de conexión en NetworkResult
suspend fun <T> llamarApi(baseUrl: String, block: suspend () -> Response<T>): NetworkResult<T> =
    withContext(Dispatchers.IO) {
        try {
            block().toNetworkResult()
        } catch (e: Exception) {
            NetworkResult.Error(mensajeErrorConexion(e, baseUrl))
        }
    }

// Convierte una respuesta de Retrofit en NetworkResult
fun <T> Response<T>.toNetworkResult(): NetworkResult<T> {
    val body = body()
    return if (isSuccessful && body != null) {
        NetworkResult.Success(body)
    } else {
        NetworkResult.Error(parseErrorMessage(this), code())
    }
}
