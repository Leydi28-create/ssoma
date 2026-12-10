package com.ssoma.app.presentation.home

import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.ui.components.CirculosDecorativos
import com.ssoma.app.core.ui.components.PlacaIcono
import com.ssoma.app.core.ui.components.sombraSuave
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.ArchivoExpandida
import com.ssoma.app.core.ui.theme.AzulBrillante
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.AzulProfundo
import com.ssoma.app.core.ui.theme.AzulSuave
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.ui.theme.Tinta
import com.ssoma.app.data.model.UsuarioDto
import com.ssoma.app.presentation.navigation.Screen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ModuleItem(
    val title: String,
    val icon: ImageVector,
    val iconColor: Color,
    // null = módulo aún no implementado
    val route: String? = null,
    val descripcion: String = "",
    // Tono claro del degradado de la placa
    val colorClaro: Color = iconColor
)

private val NOMBRES_ROL = mapOf(
    "ADMIN" to "Administrador",
    "JEFE_SEGURIDAD" to "Jefe de seguridad",
    "SUPERVISOR" to "Supervisor de seguridad",
    "CAMPO" to "Personal de campo"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    usuario: UsuarioDto?,
    noLeidas: Int = 0,
    // Clima de la obra y avisos de seguridad (tarjeta bajo el resumen)
    estadoClima: com.ssoma.app.data.clima.EstadoClima = com.ssoma.app.data.clima.EstadoClima(),
    onReintentarClima: () -> Unit = {},
    onAbrirNotificaciones: () -> Unit = {},
    onAbrirConfiguracion: () -> Unit = {},
    // Configuración > Confirmar al salir: "Atrás" en el menú pregunta antes de cerrar la app
    confirmarAlSalir: Boolean = false,
    // Reportes guardados sin conexión que aún no llegan al servidor
    pendientes: Int = 0,
    enviandoPendientes: Boolean = false,
    onEnviarPendientes: () -> Unit = {},
    onLogout: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedBottomNav by remember { mutableIntStateOf(0) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var mostrarSalir by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = confirmarAlSalir) { mostrarSalir = true }

    val modules = listOf(
        ModuleItem(t("Zanjas"), Icons.Rounded.Terrain, Color(0xFF1259D6), Screen.Zanjas.route, t("Checklist y firma"), Color(0xFF4F9BFF)),
        ModuleItem(t("Espacios confinados"), Icons.Rounded.MeetingRoom, Color(0xFF0E8FB8), Screen.EspaciosConfinados.route, t("Gases y permanencia"), Color(0xFF3FD0F0)),
        ModuleItem("EPP", Icons.Rounded.HealthAndSafety, Color(0xFF15A04F), Screen.Epp.route, t("Equipo de protección"), Color(0xFF4ADE80)),
        ModuleItem(t("Incidentes"), Icons.Rounded.Warning, Color(0xFFE5383B), Screen.Incidentes.route, t("Reportar un evento"), Color(0xFFFF7A7A)),
        ModuleItem(t("Control vehicular"), Icons.Rounded.LocalShipping, Color(0xFFF06A0F), Screen.ControlVehicular.route, t("Vigías y desvíos"), Color(0xFFFFAA55)),
        ModuleItem(t("Reportes"), Icons.Rounded.Assessment, Color(0xFF5B4BDB), Screen.Reportes.route, t("Historial y estados"), Color(0xFF9B8CFF))
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Superficie,
                tonalElevation = 0.dp,
                modifier = Modifier.sombraSuave(elevacion = 16.dp, forma = RoundedCornerShape(0.dp))
            ) {
                NavigationBarItem(
                    selected = selectedBottomNav == 0,
                    onClick = { selectedBottomNav = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = t("Inicio")) },
                    label = { Text(t("Inicio"), fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onNavigate(Screen.Mapa.route) },
                    icon = { Icon(Icons.Rounded.Map, contentDescription = t("Mapa")) },
                    label = { Text(t("Mapa")) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onNavigate(Screen.Reportes.route) },
                    icon = { Icon(Icons.Rounded.Description, contentDescription = t("Mis reportes")) },
                    label = { Text(t("Mis reportes")) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onNavigate(Screen.Perfil.route) },
                    icon = { Icon(Icons.Rounded.Person, contentDescription = t("Perfil")) },
                    label = { Text(t("Perfil")) }
                )
            }
        },
        containerColor = SurfaceGray
    ) { paddingValues ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Encabezado(
                    usuario = usuario,
                    noLeidas = noLeidas,
                    pendientes = pendientes,
                    onAbrirNotificaciones = onAbrirNotificaciones,
                    onAbrirConfiguracion = onAbrirConfiguracion,
                    onVerPendientes = { onNavigate(Screen.Reportes.route) },
                    onSalir = { showLogoutDialog = true }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                TarjetaClima(
                    estado = estadoClima,
                    onReintentar = onReintentarClima,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (pendientes > 0) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AvisoPendientes(
                        cantidad = pendientes,
                        enviando = enviandoPendientes,
                        onEnviar = onEnviarPendientes,
                        onVer = { onNavigate(Screen.Reportes.route) }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)
                ) {
                    Text(
                        t("Módulos de inspección"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = BlueDark,
                        modifier = Modifier.weight(1f)
                    )
                    Text(t("${modules.size} disponibles"), fontSize = 13.sp, color = TextMuted)
                }
            }

            itemsIndexed(modules) { indice, module ->
                TarjetaModulo(
                    module = module,
                    modifier = Modifier.padding(
                        start = if (indice % 2 == 0) 16.dp else 0.dp,
                        end = if (indice % 2 == 1) 16.dp else 0.dp
                    ),
                    onClick = {
                        if (module.route != null) {
                            onNavigate(module.route)
                        } else {
                            Toast.makeText(
                                context,
                                t("Módulo ${module.title} en desarrollo para la siguiente etapa"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }
    }

    if (mostrarSalir) {
        AlertDialog(
            onDismissRequest = { mostrarSalir = false },
            containerColor = Superficie,
            icon = { PlacaIcono(Icons.AutoMirrored.Rounded.ExitToApp, AzulBrillante, AzulMarca, tamano = 48.dp, tamanoIcono = 24.dp) },
            title = { Text(t("¿Salir de SSOMA?"), fontWeight = FontWeight.Bold, color = BlueDark) },
            text = { Text(t("La aplicación se cerrará. Tus reportes pendientes se enviarán cuando vuelvas a abrirla."), color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarSalir = false
                        (context as? android.app.Activity)?.finish()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulMarca)
                ) {
                    Text(t("Salir"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarSalir = false }) {
                    Text(t("Cancelar"), color = AzulMarca)
                }
            }
        )
    }

    if (showLogoutDialog) {
        val avisoPendientes = if (pendientes > 0) {
            t("\n\nTienes $pendientes reporte(s) sin enviar. No se borrarán: se enviarán cuando vuelvas a entrar con esta cuenta.")
        } else ""

        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = Superficie,
            icon = { PlacaIcono(Icons.AutoMirrored.Rounded.Logout, AzulBrillante, AzulMarca, tamano = 48.dp, tamanoIcono = 24.dp) },
            title = { Text(t("Cerrar sesión"), fontWeight = FontWeight.Bold, color = BlueDark) },
            text = { Text(t("¿Quieres cerrar tu sesión en SSOMA?$avisoPendientes"), color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulMarca)
                ) {
                    Text(t("Cerrar sesión"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(t("Cancelar"), color = AzulMarca)
                }
            }
        )
    }
}

@Composable
private fun Encabezado(
    usuario: UsuarioDto?,
    noLeidas: Int,
    pendientes: Int,
    onAbrirNotificaciones: () -> Unit,
    onAbrirConfiguracion: () -> Unit,
    onVerPendientes: () -> Unit,
    onSalir: () -> Unit
) {
    // Caja: degradado arriba + tarjeta flotante que lo pisa por abajo
    Box(modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(
                        Brush.verticalGradient(listOf(AzulMarca, Color(0xFF0D3FA6), AzulProfundo))
                    )
            ) {
                CirculosDecorativos(modifier = Modifier.matchParentSize())
                Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 76.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Engineering, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "SSOMA",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontFamily = ArchivoExpandida,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.weight(1f))

                        IconButton(onClick = onAbrirNotificaciones) {
                            BadgedBox(
                                badge = {
                                    if (noLeidas > 0) {
                                        Badge(containerColor = AccentRed, contentColor = Color.White) {
                                            Text(t(if (noLeidas > 9) "9+" else noLeidas.toString()), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (noLeidas > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                    contentDescription = if (noLeidas > 0) t("Notificaciones: $noLeidas sin leer") else t("Notificaciones"),
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(onClick = onAbrirConfiguracion) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = t("Configuración"),
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = onSalir) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = t("Cerrar sesión"),
                                tint = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val iniciales = usuario?.nombre
                            ?.trim()
                            ?.split(Regex("\\s+"))
                            ?.take(2)
                            ?.mapNotNull { it.firstOrNull()?.uppercase() }
                            ?.joinToString("")
                            ?.ifEmpty { null } ?: "U"
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF8EC5FF), Color.White)))
                                .padding(2.5.dp)
                                .clip(CircleShape)
                                .background(AzulMarca),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t(iniciales),
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val primerNombre = usuario?.nombre?.trim()?.substringBefore(' ')?.ifEmpty { null }
                            Text(
                                text = t(if (primerNombre != null) t("Hola, $primerNombre") else t("Hola")),
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF8EC5FF), modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = t(NOMBRES_ROL[usuario?.rol] ?: usuario?.rol.orEmpty()),
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
            // Espacio que ocupa la mitad inferior de la tarjeta flotante
            Spacer(modifier = Modifier.height(60.dp))
        }

        TarjetaResumen(
            noLeidas = noLeidas,
            pendientes = pendientes,
            onAbrirNotificaciones = onAbrirNotificaciones,
            onVerPendientes = onVerPendientes,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
        )
    }
}

/** Tarjeta flotante con el día y los dos contadores reales del usuario. */
@Composable
private fun TarjetaResumen(
    noLeidas: Int,
    pendientes: Int,
    onAbrirNotificaciones: () -> Unit,
    onVerPendientes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forma = RoundedCornerShape(20.dp)
    // Fecha en dos partes cortas: "29 nov." arriba y "Domingo" abajo (cabe con letra grande)
    val (fechaCorta, diaSemana) = remember(com.ssoma.app.core.i18n.I18n.idioma) {
        val locale = com.ssoma.app.core.i18n.I18n.locale
        val ahora = Date()
        SimpleDateFormat("d MMM", locale).format(ahora) to
            SimpleDateFormat("EEEE", locale).format(ahora).replaceFirstChar { it.uppercase() }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .sombraSuave(elevacion = 18.dp, forma = forma)
            .clip(forma)
            .background(Superficie)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DatoResumen(
            icono = Icons.Rounded.CalendarMonth,
            valor = fechaCorta,
            etiqueta = diaSemana,
            color = AzulMarca,
            modifier = Modifier.weight(1f)
        )
        Divisor()
        DatoResumen(
            icono = Icons.Rounded.Notifications,
            valor = noLeidas.toString(),
            etiqueta = t("Sin leer"),
            color = if (noLeidas > 0) AccentRed else AzulMarca,
            modifier = Modifier.weight(1f).clickable(onClick = onAbrirNotificaciones)
        )
        Divisor()
        DatoResumen(
            icono = Icons.Rounded.CloudUpload,
            valor = pendientes.toString(),
            etiqueta = t("Por enviar"),
            color = if (pendientes > 0) AccentOrange else AzulMarca,
            modifier = Modifier.weight(1f).clickable(onClick = onVerPendientes)
        )
    }
}

@Composable
private fun Divisor() {
    Box(modifier = Modifier.width(1.dp).fillMaxHeight().padding(vertical = 6.dp).background(BorderGray))
}

/** Dato vertical: ícono arriba, valor y etiqueta centrados (no se corta con letra grande). */
@Composable
private fun DatoResumen(icono: ImageVector, valor: String, etiqueta: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(t(valor), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tinta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            t(etiqueta),
            fontSize = 11.5.sp,
            color = TextMuted,
            maxLines = 2,
            lineHeight = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/** Módulo con placa de ícono en degradado y sombra de color. */
@Composable
private fun TarjetaModulo(module: ModuleItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .sombraSuave(elevacion = 10.dp, forma = forma)
            .clip(forma)
            .background(Superficie)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            PlacaIcono(
                icono = module.icon,
                colorClaro = module.colorClaro,
                colorOscuro = module.iconColor
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(AzulSuave),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowOutward, contentDescription = null, tint = AzulMarca, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = t(module.title),
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = Tinta,
            lineHeight = 19.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (module.descripcion.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = t(module.descripcion),
                fontSize = 12.5.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Aviso naranja: "2 reportes sin enviar" + botón para enviarlos ya
@Composable
private fun AvisoPendientes(cantidad: Int, enviando: Boolean, onEnviar: () -> Unit, onVer: () -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(forma)
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFF4E8), Color(0xFFFFE7D1))))
            .clickable(onClick = onVer)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlacaIcono(Icons.Rounded.CloudOff, Color(0xFFFFAA55), AccentOrange, tamano = 40.dp, tamanoIcono = 22.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                t(if (cantidad == 1) t("1 reporte sin enviar") else t("$cantidad reportes sin enviar")),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8A3A00)
            )
            Text(t("Se enviarán solos al volver la conexión"), fontSize = 12.sp, color = Color(0xFF8A3A00).copy(alpha = 0.8f))
        }
        if (enviando) {
            CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp).size(22.dp), color = AccentOrange, strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onEnviar) {
                Text(t("Enviar"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentOrange)
            }
        }
    }
}
