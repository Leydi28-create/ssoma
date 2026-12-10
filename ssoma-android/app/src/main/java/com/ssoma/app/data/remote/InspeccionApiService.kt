package com.ssoma.app.data.remote

import com.ssoma.app.data.model.EppRequest
import com.ssoma.app.data.model.EstadoRequest
import com.ssoma.app.data.model.EspacioConfinadoRequest
import com.ssoma.app.data.model.InspeccionDto
import com.ssoma.app.data.model.ObraDto
import com.ssoma.app.data.model.TrabajadorDto
import com.ssoma.app.data.model.VehicularRequest
import com.ssoma.app.data.model.ZanjaRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface InspeccionApiService {

    @GET("obras")
    suspend fun getObras(): Response<List<ObraDto>>

    // Trabajadores activos: se guardan en el celular para escanear QR sin conexión
    @GET("trabajadores")
    suspend fun listarTrabajadores(): Response<List<TrabajadorDto>>

    // X-Id-Cliente: código único del reporte para que un reintento no lo duplique en el servidor
    @POST("inspecciones/zanjas")
    suspend fun crearZanja(
        @Header("X-Id-Cliente") idCliente: String? = null,
        @Body request: ZanjaRequest
    ): Response<InspeccionDto>

    @POST("inspecciones/epp")
    suspend fun crearEpp(
        @Header("X-Id-Cliente") idCliente: String? = null,
        @Body request: EppRequest
    ): Response<InspeccionDto>

    @POST("inspecciones/vehicular")
    suspend fun crearVehicular(
        @Header("X-Id-Cliente") idCliente: String? = null,
        @Body request: VehicularRequest
    ): Response<InspeccionDto>

    @GET("inspecciones")
    suspend fun listar(
        @Query("tipo") tipo: String? = null,
        @Query("estado") estado: String? = null
    ): Response<List<InspeccionDto>>

    @GET("trabajadores/qr/{codigo}")
    suspend fun getTrabajadorPorQr(
        @Path("codigo") codigo: String
    ): Response<TrabajadorDto>

    @POST("inspecciones/espacios-confinados")
    suspend fun registrarIngresoConfinado(
        @Body request: EspacioConfinadoRequest
    ): Response<InspeccionDto>

    @GET("inspecciones/espacios-confinados/activos")
    suspend fun getConfinadosActivos(): Response<List<InspeccionDto>>

    @PATCH("inspecciones/{id}/salida")
    suspend fun registrarSalida(
        @Path("id") id: Int
    ): Response<InspeccionDto>

    @GET("inspecciones/{id}")
    suspend fun obtener(
        @Path("id") id: Int
    ): Response<InspeccionDto>

    @PATCH("inspecciones/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: Int,
        @Body request: EstadoRequest
    ): Response<InspeccionDto>
}
