package com.ssoma.app

import android.app.Application
import com.ssoma.app.core.data.SessionManager
import com.ssoma.app.core.network.ApiClient
import com.ssoma.app.core.notificaciones.AvisosSistema
import com.ssoma.app.core.offline.AlmacenLocal
import com.ssoma.app.core.offline.ColaPendientes
import com.ssoma.app.core.offline.Sincronizador
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.ssoma.app.data.repository.AuthRepository
import com.ssoma.app.data.repository.IncidenteRepository
import com.ssoma.app.data.repository.InspeccionRepository
import com.ssoma.app.data.repository.MapaRepository
import com.ssoma.app.data.repository.NotificacionRepository
import com.ssoma.app.data.repository.ReporteRepository

class SSOMAApp : Application() {

    lateinit var sessionManager: SessionManager
        private set

    // Configuración: modo oscuro, idioma, notificaciones, confirmar al salir
    lateinit var preferencias: com.ssoma.app.core.data.Preferencias
        private set

    lateinit var authRepository: AuthRepository
        private set

    lateinit var inspeccionRepository: InspeccionRepository
        private set

    lateinit var incidenteRepository: IncidenteRepository
        private set

    lateinit var reporteRepository: ReporteRepository
        private set

    lateinit var mapaRepository: MapaRepository
        private set

    lateinit var notificacionRepository: NotificacionRepository
        private set

    // Clima de la obra (Open-Meteo) para la tarjeta del menú
    lateinit var climaRepository: com.ssoma.app.data.clima.ClimaRepository
        private set

    // Modo sin conexión
    lateinit var almacenLocal: AlmacenLocal
        private set

    lateinit var colaPendientes: ColaPendientes
        private set

    lateinit var sincronizador: Sincronizador
        private set

    // Campanita: burbuja roja + avisos en la barra del celular
    lateinit var avisos: AvisosSistema
        private set

    // Vive mientras la app está abierta; aquí corre el envío automático de pendientes
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferencias = com.ssoma.app.core.data.Preferencias(this)
        sessionManager = SessionManager(this)
        ApiClient.initialize(sessionManager)
        authRepository = AuthRepository(sessionManager)
        almacenLocal = AlmacenLocal(this)
        colaPendientes = ColaPendientes(this, sessionManager)
        inspeccionRepository = InspeccionRepository(sessionManager, almacenLocal, colaPendientes)
        incidenteRepository = IncidenteRepository(sessionManager, almacenLocal, colaPendientes)
        reporteRepository = ReporteRepository(sessionManager, almacenLocal)
        mapaRepository = MapaRepository(sessionManager)
        climaRepository = com.ssoma.app.data.clima.ClimaRepository(mapaRepository)
        notificacionRepository = NotificacionRepository(sessionManager)
        sincronizador = Sincronizador(this, sessionManager, colaPendientes, inspeccionRepository, incidenteRepository)
        sincronizador.iniciar(appScope)
        avisos = AvisosSistema(this, sessionManager, notificacionRepository)
        avisos.iniciar(appScope)
    }

    companion object {
        lateinit var instance: SSOMAApp
            private set
    }
}
