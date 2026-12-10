package com.ssoma.app.presentation.navigation

import kotlinx.coroutines.launch
import com.ssoma.app.core.i18n.t

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ssoma.app.presentation.notificaciones.NotificacionesScreen
import com.ssoma.app.presentation.notificaciones.NotificacionesViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ssoma.app.SSOMAApp
import com.ssoma.app.presentation.auth.AuthUiState
import com.ssoma.app.presentation.auth.AuthViewModel
import com.ssoma.app.presentation.auth.LoginScreen
import com.ssoma.app.presentation.auth.RegisterScreen
import com.ssoma.app.presentation.auth.WelcomeScreen
import com.ssoma.app.presentation.confinados.EspacioConfinadoScreen
import com.ssoma.app.presentation.confinados.EspacioConfinadoViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.ssoma.app.presentation.perfil.PerfilScreen
import com.ssoma.app.presentation.perfil.PerfilViewModel
import com.ssoma.app.presentation.mapa.MapaScreen
import com.ssoma.app.presentation.mapa.MapaViewModel
import com.ssoma.app.presentation.reportes.ROLES_APROBACION
import com.ssoma.app.presentation.reportes.ReporteDetalleScreen
import com.ssoma.app.presentation.reportes.ReporteDetalleViewModel
import com.ssoma.app.presentation.reportes.ReportesScreen
import com.ssoma.app.presentation.reportes.ReportesViewModel
import com.ssoma.app.presentation.vehicular.ControlVehicularScreen
import com.ssoma.app.presentation.vehicular.ControlVehicularViewModel
import com.ssoma.app.presentation.epp.EppScreen
import com.ssoma.app.presentation.epp.EppViewModel
import com.ssoma.app.presentation.home.HomeScreen
import com.ssoma.app.presentation.incidentes.IncidenteScreen
import com.ssoma.app.presentation.incidentes.IncidenteViewModel
import com.ssoma.app.presentation.zanjas.ZanjaScreen
import com.ssoma.app.presentation.zanjas.ZanjaViewModel

@Composable
fun NavGraph(
    viewModel: AuthViewModel,
    navController: NavHostController = rememberNavController()
) {
    val uiState by viewModel.uiState.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()

    // Redirigir a Home cuando el login o registro sea exitoso
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Welcome.route) { inclusive = true }
            }
        }
    }

    // Si el servidor rechazó el token, volver al login desde cualquier pantalla
    val context = LocalContext.current
    val sessionManager = SSOMAApp.instance.sessionManager
    val sesionExpirada by sessionManager.sesionExpirada.collectAsState()
    LaunchedEffect(sesionExpirada) {
        if (sesionExpirada) {
            viewModel.logout()
            Toast.makeText(context, t("Tu sesión expiró. Vuelve a ingresar."), Toast.LENGTH_LONG).show()
            // Se limpia toda la pila y se deja Bienvenida debajo del Login para que "Atrás" funcione
            navController.navigate(Screen.Welcome.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
            navController.navigate(Screen.Login.route)
            sessionManager.avisoExpiracionMostrado()
        }
    }

    // Al tocar una notificación del celular se abre la pantalla de avisos (si hay sesión)
    val avisos = SSOMAApp.instance.avisos
    val abrirNotificaciones by avisos.abrirNotificaciones.collectAsState()
    LaunchedEffect(abrirNotificaciones) {
        if (abrirNotificaciones) {
            if (sessionManager.getToken() != null) navController.navigate(Screen.Notificaciones.route)
            avisos.aperturaAtendida()
        }
    }

    val startDestination = if (viewModel.isLoggedIn) {
        Screen.Home.route
    } else {
        Screen.Welcome.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                serverUrl = serverUrl,
                onUpdateServerUrl = { viewModel.updateServerUrl(it) }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                uiState = uiState,
                onLogin = { email, pass -> viewModel.login(email, pass) },
                onNavigateBack = { navController.popBackStack() },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                serverUrl = serverUrl,
                onResetState = { viewModel.resetState() }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                uiState = uiState,
                onRegister = { nombre, email, pass -> viewModel.register(nombre, email, pass) },
                onNavigateBack = { navController.popBackStack() },
                onResetState = { viewModel.resetState() }
            )
        }

        composable(Screen.Home.route) {
            // Burbuja roja: la actualiza AvisosSistema cada 15 s; al entrar al menú se pide ya
            val noLeidas by avisos.noLeidas.collectAsState()
            LaunchedEffect(Unit) { avisos.actualizarAhora() }

            // Android 13+: pedir una vez el permiso para mostrar avisos en la barra del celular
            val permisoAvisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !avisos.tienePermiso()) {
                    permisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val app = SSOMAApp.instance
            val todosPendientes by app.colaPendientes.pendientes.collectAsState()
            val enviandoPendientes by app.sincronizador.enviando.collectAsState()
            val confirmarSalir by app.preferencias.confirmarSalir.collectAsState()

            // Clima de la obra: se consulta al entrar al menú y luego cada 15 minutos
            val estadoClima by app.climaRepository.estado.collectAsState()
            val alcanceClima = androidx.compose.runtime.rememberCoroutineScope()
            LaunchedEffect(Unit) {
                while (true) {
                    app.climaRepository.actualizar()
                    kotlinx.coroutines.delay(15 * 60 * 1000L)
                }
            }

            HomeScreen(
                usuario = viewModel.currentUser,
                noLeidas = noLeidas,
                estadoClima = estadoClima,
                onReintentarClima = { alcanceClima.launch { app.climaRepository.actualizar(forzar = true) } },
                onAbrirNotificaciones = { navController.navigate(Screen.Notificaciones.route) },
                onAbrirConfiguracion = { navController.navigate(Screen.Configuracion.route) },
                confirmarAlSalir = confirmarSalir,
                pendientes = app.colaPendientes.delUsuarioActual(todosPendientes).size,
                enviandoPendientes = enviandoPendientes,
                onEnviarPendientes = { app.sincronizador.enviarAhora() },
                onLogout = {
                    app.climaRepository.limpiar()
                    viewModel.logout()
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(Screen.Configuracion.route) {
            com.ssoma.app.presentation.configuracion.ConfiguracionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Zanjas.route) {
            val zanjaViewModel: ZanjaViewModel = viewModel(
                factory = ZanjaViewModel.Factory(SSOMAApp.instance.inspeccionRepository)
            )
            ZanjaScreen(
                viewModel = zanjaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.EspaciosConfinados.route) {
            val confinadoViewModel: EspacioConfinadoViewModel = viewModel(
                factory = EspacioConfinadoViewModel.Factory(SSOMAApp.instance.inspeccionRepository)
            )
            EspacioConfinadoScreen(
                viewModel = confinadoViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Epp.route) {
            val eppViewModel: EppViewModel = viewModel(
                factory = EppViewModel.Factory(SSOMAApp.instance.inspeccionRepository)
            )
            EppScreen(
                viewModel = eppViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Incidentes.route) {
            val incidenteViewModel: IncidenteViewModel = viewModel(
                factory = IncidenteViewModel.Factory(
                    SSOMAApp.instance.incidenteRepository,
                    SSOMAApp.instance.inspeccionRepository
                )
            )
            IncidenteScreen(
                viewModel = incidenteViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ControlVehicular.route) {
            val vehicularViewModel: ControlVehicularViewModel = viewModel(
                factory = ControlVehicularViewModel.Factory(SSOMAApp.instance.inspeccionRepository)
            )
            ControlVehicularScreen(
                viewModel = vehicularViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Reportes.route) { entrada ->
            val reportesViewModel: ReportesViewModel = viewModel(
                factory = ReportesViewModel.Factory(
                    SSOMAApp.instance.reporteRepository,
                    SSOMAApp.instance.colaPendientes,
                    SSOMAApp.instance.sincronizador
                )
            )
            // El detalle deja "recargar" = true si se aprobó o devolvió un reporte
            val recargar by entrada.savedStateHandle.getStateFlow("recargar", false).collectAsState()
            LaunchedEffect(recargar) {
                if (recargar) {
                    reportesViewModel.cargar()
                    entrada.savedStateHandle["recargar"] = false
                }
            }
            ReportesScreen(
                viewModel = reportesViewModel,
                onNavigateBack = { navController.popBackStack() },
                onAbrir = { reporte -> navController.navigate(Screen.ReporteDetalle.crear(reporte.origen, reporte.id)) }
            )
        }

        composable(Screen.Perfil.route) {
            val perfilViewModel: PerfilViewModel = viewModel(
                factory = PerfilViewModel.Factory(SSOMAApp.instance.authRepository)
            )
            PerfilScreen(
                viewModel = perfilViewModel,
                onNavigateBack = { navController.popBackStack() },
                onVerReportes = { navController.navigate(Screen.Reportes.route) },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Notificaciones.route) {
            val notificacionesViewModel: NotificacionesViewModel = viewModel(
                factory = NotificacionesViewModel.Factory(SSOMAApp.instance.notificacionRepository)
            )
            // Ya se están viendo: quitar los avisos de la barra del celular
            LaunchedEffect(Unit) { avisos.limpiarBandeja() }
            NotificacionesScreen(
                viewModel = notificacionesViewModel,
                onNavigateBack = { navController.popBackStack() },
                onAbrirReporte = { origen, id -> navController.navigate(Screen.ReporteDetalle.crear(origen, id)) }
            )
        }

        composable(Screen.Mapa.route) {
            // Crear y eliminar zonas: solo admin y jefe de seguridad (igual que en el backend)
            val puedeEditar = SSOMAApp.instance.sessionManager.getUser()?.rol in ROLES_APROBACION
            val mapaViewModel: MapaViewModel = viewModel(
                factory = MapaViewModel.Factory(SSOMAApp.instance.mapaRepository, puedeEditar)
            )
            MapaScreen(
                viewModel = mapaViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            Screen.ReporteDetalle.route,
            arguments = listOf(
                navArgument("origen") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) { entrada ->
            val origen = entrada.arguments?.getString("origen") ?: "INSPECCION"
            val id = entrada.arguments?.getInt("id") ?: 0
            val detalleViewModel: ReporteDetalleViewModel = viewModel(
                factory = ReporteDetalleViewModel.Factory(
                    origen,
                    id,
                    SSOMAApp.instance.inspeccionRepository,
                    SSOMAApp.instance.incidenteRepository
                )
            )
            ReporteDetalleScreen(
                viewModel = detalleViewModel,
                onNavigateBack = { estadoCambiado ->
                    if (estadoCambiado) navController.previousBackStackEntry?.savedStateHandle?.set("recargar", true)
                    navController.popBackStack()
                }
            )
        }
    }
}
