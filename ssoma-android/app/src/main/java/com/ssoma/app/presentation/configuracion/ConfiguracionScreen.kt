package com.ssoma.app.presentation.configuracion

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.BuildConfig
import com.ssoma.app.SSOMAApp
import com.ssoma.app.core.i18n.I18n
import com.ssoma.app.core.i18n.t
import com.ssoma.app.core.ui.components.PlacaIcono
import com.ssoma.app.core.ui.components.sombraSuave
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentPurple
import com.ssoma.app.core.ui.theme.AccentTeal
import com.ssoma.app.core.ui.theme.AzulBrillante
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.AzulProfundo
import com.ssoma.app.core.ui.theme.AzulSuave
import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.DegradadoBarra
import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.ui.theme.Tinta

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(onNavigateBack: () -> Unit) {
    val app = SSOMAApp.instance
    val preferencias = app.preferencias
    val context = LocalContext.current

    val modoOscuro by preferencias.modoOscuro.collectAsState()
    val confirmarSalir by preferencias.confirmarSalir.collectAsState()
    val notificaciones by preferencias.notificaciones.collectAsState()
    val sonido by preferencias.sonido.collectAsState()
    val idioma by preferencias.idioma.collectAsState()
    val permisoSistema = app.avisos.tienePermiso()

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Configuración"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("Atrás"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = SurfaceGray
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // ---------- Apariencia ----------
            TituloSeccion(t("Apariencia"))
            Seccion {
                FilaInterruptor(
                    icono = Icons.Rounded.DarkMode,
                    colores = Color(0xFF6D7BFF) to AzulProfundo,
                    titulo = t("Modo oscuro"),
                    descripcion = t("Cambiar la apariencia de la aplicación a tema oscuro"),
                    activo = modoOscuro,
                    onCambio = preferencias::setModoOscuro
                )
                Divisor()
                Fila(
                    icono = Icons.Rounded.Language,
                    colores = Color(0xFF3FD0F0) to AccentTeal,
                    titulo = t("Idioma"),
                    descripcion = t("Idioma de los textos de la aplicación")
                ) {}
                SelectorIdioma(
                    actual = idioma,
                    onElegir = preferencias::setIdioma,
                    modifier = Modifier.padding(start = 70.dp, end = 16.dp, bottom = 16.dp)
                )
            }

            // ---------- Notificaciones ----------
            TituloSeccion(t("Notificaciones"))
            Seccion {
                FilaInterruptor(
                    icono = Icons.Rounded.NotificationsActive,
                    colores = Color(0xFFFFAA55) to AccentOrange,
                    titulo = t("Recibir notificaciones"),
                    descripcion = t("Avisos de incidentes nuevos y de tus reportes aprobados o devueltos"),
                    activo = notificaciones,
                    onCambio = preferencias::setNotificaciones
                )
                // El permiso del sistema está apagado: los avisos no llegarán aunque el interruptor esté activo
                if (notificaciones && !permisoSistema) {
                    Column(
                        modifier = Modifier
                            .padding(start = 70.dp, end = 16.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentOrange.copy(alpha = 0.12f))
                            .padding(12.dp)
                    ) {
                        Text(
                            t("Activa las notificaciones del celular para SSOMA en los ajustes del sistema."),
                            fontSize = 13.sp,
                            color = Tinta
                        )
                        TextButton(
                            onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                } else {
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(android.net.Uri.fromParts("package", context.packageName, null))
                                }
                                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(t("Abrir ajustes"), fontWeight = FontWeight.Bold, color = AccentOrange)
                        }
                    }
                }
                Divisor()
                FilaInterruptor(
                    icono = Icons.Rounded.VolumeUp,
                    colores = Color(0xFF9B8CFF) to AccentPurple,
                    titulo = t("Sonido"),
                    descripcion = t("Reproducir sonido al llegar un aviso. Si está apagado, solo vibra"),
                    activo = sonido,
                    habilitado = notificaciones,
                    onCambio = preferencias::setSonido
                )
            }

            // ---------- General ----------
            TituloSeccion(t("General"))
            Seccion {
                FilaInterruptor(
                    icono = Icons.AutoMirrored.Rounded.ExitToApp,
                    colores = AzulBrillante to AzulMarca,
                    titulo = t("Confirmar al salir"),
                    descripcion = t("Solicitar confirmación antes de cerrar la aplicación"),
                    activo = confirmarSalir,
                    onCambio = preferencias::setConfirmarSalir
                )
            }

            // ---------- Acerca de ----------
            TituloSeccion(t("Acerca de"))
            Seccion {
                Fila(
                    icono = Icons.Rounded.Info,
                    colores = AzulBrillante to AzulMarca,
                    titulo = t("Versión"),
                    descripcion = "SSOMA"
                ) {
                    Text(BuildConfig.VERSION_NAME, fontWeight = FontWeight.Bold, color = Tinta, fontSize = 15.sp)
                }
                Divisor()
                Fila(
                    icono = Icons.Rounded.Dns,
                    colores = Color(0xFF64748B) to Color(0xFF334155),
                    titulo = t("Servidor"),
                    descripcion = app.sessionManager.getServerBaseUrl()
                ) {}
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        texto,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = AzulMarca,
        modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun Seccion(contenido: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(elevacion = 8.dp, forma = forma)
            .clip(forma)
            .background(Superficie),
        content = contenido
    )
}

@Composable
private fun Divisor() {
    HorizontalDivider(color = BorderGray, modifier = Modifier.padding(start = 70.dp))
}

@Composable
private fun Fila(
    icono: ImageVector,
    colores: Pair<Color, Color>,
    titulo: String,
    descripcion: String,
    modifier: Modifier = Modifier,
    accion: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlacaIcono(icono, colores.first, colores.second, tamano = 40.dp, tamanoIcono = 21.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = Tinta)
            Text(descripcion, fontSize = 13.sp, color = TextMuted, lineHeight = 17.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        accion()
    }
}

@Composable
private fun FilaInterruptor(
    icono: ImageVector,
    colores: Pair<Color, Color>,
    titulo: String,
    descripcion: String,
    activo: Boolean,
    habilitado: Boolean = true,
    onCambio: (Boolean) -> Unit
) {
    Fila(
        icono = icono,
        colores = colores,
        titulo = titulo,
        descripcion = descripcion,
        modifier = Modifier
            .alpha(if (habilitado) 1f else 0.45f)
            .clickable(enabled = habilitado) { onCambio(!activo) }
    ) {
        Switch(
            checked = activo,
            onCheckedChange = onCambio,
            enabled = habilitado,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AzulMarca,
                checkedBorderColor = AzulMarca,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = AzulSuave,
                uncheckedBorderColor = BorderGray
            )
        )
    }
}

/** Dos botones tipo pastilla: Español / English. */
@Composable
private fun SelectorIdioma(actual: String, onElegir: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AzulSuave)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OpcionIdioma("🇵🇪  Español", actual == I18n.ES, Modifier.weight(1f)) { onElegir(I18n.ES) }
        OpcionIdioma("🇺🇸  English", actual == I18n.EN, Modifier.weight(1f)) { onElegir(I18n.EN) }
    }
}

@Composable
private fun OpcionIdioma(texto: String, elegido: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .then(if (elegido) Modifier.sombraSuave(elevacion = 6.dp, forma = forma) else Modifier)
            .clip(forma)
            .background(if (elegido) Brush.horizontalGradient(listOf(AzulBrillante, AzulMarca)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            fontSize = 14.sp,
            fontWeight = if (elegido) FontWeight.Bold else FontWeight.Medium,
            color = if (elegido) Color.White else BlueDark
        )
    }
}
