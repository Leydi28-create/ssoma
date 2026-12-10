package com.ssoma.app.data.repository

import com.ssoma.app.core.i18n.t

import com.google.gson.reflect.TypeToken
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.offline.AlmacenLocal
import com.ssoma.app.core.offline.ColaPendientes
import com.ssoma.app.core.offline.ResultadoEnvio
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.network.NetworkResult
import com.ssoma.app.core.network.llamarApi
import com.ssoma.app.data.model.EppRequest
import com.ssoma.app.data.model.EstadoRequest
import com.ssoma.app.data.model.EspacioConfinadoRequest
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.model.ObraDto
import com.ssoma.app.data.model.TrabajadorDto
import com.ssoma.app.data.model.VehicularRequest
import com.ssoma.app.data.model.ZanjaRequest
import retrofit2.Response

class InspeccionRepository(
    private val sessionManager: SessionManager,
    private val almacen: AlmacenLocal,
    private val cola: ColaPendientes
) {

    // Se obtiene en cada llamada porque Retrofit se reconstruye si cambia la URL del servidor
    private val api get() = ApiClient.inspeccionApiService

    // Con conexión trae las obras del servidor y guarda una copia; sin conexión usa esa copia
    suspend fun getObras(): NetworkResult<List<ObraDto>> {
        val result = request { api.getObras() }
        if (result is NetworkResult.Success) almacen.guardar(CLAVE_OBRAS, result.data)
        if (result is NetworkResult.Error && result.statusCode == null) {
            almacen.leer<List<ObraDto>>(CLAVE_OBRAS, TIPO_OBRAS)?.let { return NetworkResult.Success(it) }
        }
        return result
    }

    // Descarga obras y trabajadores para tenerlos en el celular. true si se pudo.
    suspend fun actualizarCopiaLocal(): Boolean {
        val obras = request { api.getObras() }
        if (obras is NetworkResult.Success) almacen.guardar(CLAVE_OBRAS, obras.data)
        val trabajadores = request { api.listarTrabajadores() }
        if (trabajadores is NetworkResult.Success) almacen.guardar(CLAVE_TRABAJADORES, trabajadores.data)
        return obras is NetworkResult.Success && trabajadores is NetworkResult.Success
    }

    suspend fun crearZanja(request: ZanjaRequest, idCliente: String? = null): NetworkResult<InspeccionDto> =
        request { api.crearZanja(idCliente = idCliente, request = request) }

    suspend fun crearEpp(request: EppRequest, idCliente: String? = null): NetworkResult<InspeccionDto> =
        request { api.crearEpp(idCliente = idCliente, request = request) }

    suspend fun crearVehicular(request: VehicularRequest, idCliente: String? = null): NetworkResult<InspeccionDto> =
        request { api.crearVehicular(idCliente = idCliente, request = request) }

    // Sin conexión busca el código en la lista de trabajadores guardada en el celular
    suspend fun getTrabajadorPorQr(codigo: String): NetworkResult<TrabajadorDto> {
        val limpio = codigo.trim()
        val result = request { api.getTrabajadorPorQr(limpio) }
        if (result is NetworkResult.Error && result.statusCode == null) {
            val guardados = almacen.leer<List<TrabajadorDto>>(CLAVE_TRABAJADORES, TIPO_TRABAJADORES)
                ?: return NetworkResult.Error(
                    t("Sin conexión y todavía no hay trabajadores guardados en el celular. ") +
                        "Conéctate una vez para descargarlos."
                )
            return guardados.firstOrNull { it.codigoQr.equals(limpio, ignoreCase = true) }
                ?.let { NetworkResult.Success(it) }
                ?: NetworkResult.Error(t("Sin conexión: el código $limpio no está entre los trabajadores guardados en el celular."), 404)
        }
        return result
    }

    // --- Versiones que guardan en el celular si no hay conexión ---

    suspend fun crearZanjaOEncolar(request: ZanjaRequest): ResultadoEnvio<InspeccionDto> =
        cola.enviarOEncolar(
            "ZANJA", "Inspección de zanja", "Profundidad ${request.profundidad} m",
            System.currentTimeMillis(), request
        ) { id -> crearZanja(request, id) }

    suspend fun crearEppOEncolar(request: EppRequest, trabajador: String): ResultadoEnvio<InspeccionDto> =
        cola.enviarOEncolar(
            "EPP", "Control de EPP", "Trabajador: $trabajador",
            System.currentTimeMillis(), request
        ) { id -> crearEpp(request, id) }

    suspend fun crearVehicularOEncolar(request: VehicularRequest, vigia: String): ResultadoEnvio<InspeccionDto> =
        cola.enviarOEncolar(
            "VEHICULAR", "Control vehicular", "Vigía: $vigia",
            System.currentTimeMillis(), request
        ) { id -> crearVehicular(request, id) }

    suspend fun registrarIngresoConfinado(request: EspacioConfinadoRequest): NetworkResult<InspeccionDto> =
        request { api.registrarIngresoConfinado(request) }

    suspend fun getConfinadosActivos(): NetworkResult<List<InspeccionDto>> =
        request { api.getConfinadosActivos() }

    suspend fun registrarSalida(id: Int): NetworkResult<InspeccionDto> =
        request { api.registrarSalida(id) }

    suspend fun obtener(id: Int): NetworkResult<InspeccionDto> = request { api.obtener(id) }

    suspend fun cambiarEstado(id: Int, estado: String): NetworkResult<InspeccionDto> =
        request { api.cambiarEstado(id, EstadoRequest(estado)) }

    private suspend fun <T> request(block: suspend () -> Response<T>): NetworkResult<T> =
        llamarApi(sessionManager.getServerBaseUrl(), block)

    private companion object {
        const val CLAVE_OBRAS = "obras"
        const val CLAVE_TRABAJADORES = "trabajadores"
        val TIPO_OBRAS = object : TypeToken<List<ObraDto>>() {}.type
        val TIPO_TRABAJADORES = object : TypeToken<List<TrabajadorDto>>() {}.type
    }
}
