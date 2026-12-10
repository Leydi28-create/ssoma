package com.ssoma.app.core.network

import com.ssoma.app.core.i18n.t

import com.ssoma.app.BuildConfig
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.data.remote.AuthApiService
import com.ssoma.app.data.remote.IncidenteApiService
import com.ssoma.app.data.remote.InspeccionApiService
import com.ssoma.app.data.remote.MapaApiService
import com.ssoma.app.data.remote.NotificacionApiService
import com.ssoma.app.data.remote.ReporteApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private lateinit var sessionManager: SessionManager
    private var retrofit: Retrofit? = null

    fun initialize(sessionManager: SessionManager) {
        this.sessionManager = sessionManager
        rebuildRetrofit()
    }

    fun rebuildRetrofit() {
        // Solo en la versión de pruebas y sin cuerpos: BODY copiaba al registro del celular
        // el token de sesión y las fotos completas en base64 (inseguro y lento)
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(logging)
            // Con datos móviles subir 5 fotos puede tardar: más margen para leer y escribir
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        retrofit = Retrofit.Builder()
            .baseUrl(sessionManager.getServerBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApiService: AuthApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(AuthApiService::class.java)
        }

    val inspeccionApiService: InspeccionApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(InspeccionApiService::class.java)
        }

    val incidenteApiService: IncidenteApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(IncidenteApiService::class.java)
        }

    val reporteApiService: ReporteApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(ReporteApiService::class.java)
        }

    val mapaApiService: MapaApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(MapaApiService::class.java)
        }

    val notificacionApiService: NotificacionApiService
        get() {
            if (retrofit == null) {
                rebuildRetrofit()
            }
            return retrofit!!.create(NotificacionApiService::class.java)
        }
}
