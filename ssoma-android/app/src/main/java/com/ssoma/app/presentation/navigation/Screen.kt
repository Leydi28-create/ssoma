package com.ssoma.app.presentation.navigation

sealed class Screen(val route: String) {
    data object Welcome : Screen("welcome")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Zanjas : Screen("zanjas")
    data object EspaciosConfinados : Screen("espacios_confinados")
    data object Epp : Screen("epp")
    data object Incidentes : Screen("incidentes")
    data object ControlVehicular : Screen("control_vehicular")
    data object Reportes : Screen("reportes")
    data object Mapa : Screen("mapa")
    data object Perfil : Screen("perfil")
    data object Notificaciones : Screen("notificaciones")
    data object Configuracion : Screen("configuracion")
    data object ReporteDetalle : Screen("reporte/{origen}/{id}") {
        // origen = INSPECCION o INCIDENTE
        fun crear(origen: String, id: Int) = "reporte/$origen/$id"
    }
}
