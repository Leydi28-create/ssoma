package com.ssoma.app.presentation.perfil

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.SSOMAApp
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.SeccionTitulo
import com.ssoma.app.core.ui.components.TarjetaBlanca
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.presentation.reportes.ICONOS_TIPO

private val NOMBRES_ROL = mapOf(
    "ADMIN" to "Administrador",
    "JEFE_SEGURIDAD" to "Jefe de seguridad",
    "SUPERVISOR" to "Supervisor de seguridad",
    "CAMPO" to "Personal de campo"
)

// Orden y etiquetas de las estadísticas, con el mismo ícono que en el menú
private val TIPOS_ESTADISTICA = listOf(
    "ZANJA" to "Zanjas",
    "ESPACIO_CONFINADO" to "Espacios confinados",
    "EPP" to "EPP",
    "VEHICULAR" to "Control vehicular",
    "INCIDENTE" to "Incidentes"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    onNavigateBack: () -> Unit,
    onVerReportes: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val usuario = uiState.usuario

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Mi perfil"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Atrás"))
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
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // Cabecera azul con avatar, nombre y rol
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BluePrimary, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .padding(top = 8.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Superficie),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t(iniciales(usuario?.nombre)), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = BluePrimary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(t(usuario?.nombre ?: "-"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(t(NOMBRES_ROL[usuario?.rol] ?: usuario?.rol.orEmpty()), fontSize = 13.sp, color = Color.White)
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                if (uiState.cargando) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BluePrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                uiState.error?.let {
                    BannerError(it, onClick = { viewModel.limpiarError(); viewModel.cargar() })
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Estadísticas
                uiState.estadisticas?.let { e ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TarjetaNumero("Reportes", e.total.toString(), BluePrimary, Modifier.weight(1f))
                        TarjetaNumero("En revisión", e.enRevision.toString(), if (e.enRevision > 0) AccentOrange else TextMuted, Modifier.weight(1f))
                    }
                    SeccionTitulo(t("Mis reportes por tipo"))
                    TarjetaBlanca {
                        TIPOS_ESTADISTICA.forEachIndexed { index, (tipo, etiqueta) ->
                            val (icono, color) = ICONOS_TIPO.getValue(tipo)
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(t(etiqueta), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
                                Text("${e.porTipo[tipo] ?: 0}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                            if (index < TIPOS_ESTADISTICA.lastIndex) HorizontalDivider(color = BorderGray)
                        }
                        e.ultimoReporte?.let { iso ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                t("Último reporte: ${Fechas.parseIso(iso)?.let { Fechas.fechaHora(it) } ?: iso}"),
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                    TextButton(onClick = onVerReportes, modifier = Modifier.align(Alignment.End)) {
                        Text(t("Ver mis reportes"), color = BluePrimary)
                    }
                }

                SeccionTitulo(t("Cuenta"))
                TarjetaBlanca {
                    FilaDato(Icons.Default.Email, t("Correo"), usuario?.email ?: "-")
                    HorizontalDivider(color = BorderGray)
                    FilaDato(Icons.Default.Badge, t("Rol"), NOMBRES_ROL[usuario?.rol] ?: usuario?.rol.orEmpty())
                    HorizontalDivider(color = BorderGray)
                    FilaDato(
                        Icons.Default.Event,
                        t("Miembro desde"),
                        Fechas.parseIso(usuario?.creadoEn)?.let { Fechas.fechaHora(it).substringBefore(" ") } ?: "-"
                    )
                }

                SeccionTitulo(t("Seguridad"))
                TarjetaBlanca {
                    FilaAccion(Icons.Default.Edit, "Editar nombre") { viewModel.abrir(DialogoPerfil.NOMBRE) }
                    HorizontalDivider(color = BorderGray)
                    FilaAccion(Icons.Default.Lock, "Cambiar contraseña") { viewModel.abrir(DialogoPerfil.PASSWORD) }
                }

                SeccionTitulo(t("Aplicación"))
                TarjetaBlanca {
                    FilaDato(Icons.Default.Dns, t("Servidor"), remember { SSOMAApp.instance.sessionManager.getServerBaseUrl() })
                    HorizontalDivider(color = BorderGray)
                    FilaDato(Icons.Default.Info, t("Versión"), remember { versionApp(context) })
                }

                Spacer(modifier = Modifier.height(20.dp))
                OutlinedButton(
                    onClick = { viewModel.abrir(DialogoPerfil.CERRAR_SESION) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(t("Cerrar sesión"), fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    when (uiState.dialogo) {
        DialogoPerfil.NOMBRE -> DialogoNombre(
            nombreActual = usuario?.nombre.orEmpty(),
            guardando = uiState.guardando,
            error = uiState.errorDialogo,
            onGuardar = viewModel::guardarNombre,
            onCancelar = viewModel::cerrarDialogo
        )
        DialogoPerfil.PASSWORD -> DialogoPassword(
            guardando = uiState.guardando,
            error = uiState.errorDialogo,
            onGuardar = viewModel::cambiarPassword,
            onCancelar = viewModel::cerrarDialogo
        )
        DialogoPerfil.CERRAR_SESION -> AlertDialog(
            onDismissRequest = viewModel::cerrarDialogo,
            title = { Text(t("Cerrar sesión")) },
            text = { Text(t("¿Seguro que deseas cerrar tu sesión en SSOMA?")) },
            confirmButton = {
                Button(
                    onClick = { viewModel.cerrarDialogo(); onLogout() },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text(t("Cerrar sesión")) }
            },
            dismissButton = { TextButton(onClick = viewModel::cerrarDialogo) { Text(t("Cancelar")) } }
        )
        DialogoPerfil.NINGUNO -> Unit
    }
}

private fun iniciales(nombre: String?): String =
    nombre.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

private fun versionApp(context: android.content.Context): String = runCatching {
    @Suppress("DEPRECATION")
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "-"
}.getOrDefault("-")

@Composable
private fun TarjetaNumero(titulo: String, valor: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(t(titulo), fontSize = 12.sp, color = TextMuted)
            Text(t(valor), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun FilaDato(icono: ImageVector, etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(t(etiqueta), fontSize = 12.sp, color = TextMuted)
            Text(t(valor), fontSize = 14.sp, color = TextDark)
        }
    }
}

@Composable
private fun FilaAccion(icono: ImageVector, texto: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(t(texto), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun DialogoNombre(
    nombreActual: String,
    guardando: Boolean,
    error: String?,
    onGuardar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by remember { mutableStateOf(nombreActual) }
    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text(t("Editar nombre")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= 120) nombre = it },
                    label = { Text(t("Nombre completo")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(t(it), color = AccentRed, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(nombre) }, enabled = !guardando && nombre.isNotBlank()) {
                Text(t(if (guardando) t("Guardando...") else t("Guardar")))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !guardando) { Text(t("Cancelar")) } }
    )
}

@Composable
private fun DialogoPassword(
    guardando: Boolean,
    error: String?,
    onGuardar: (actual: String, nueva: String, confirmar: String) -> Unit,
    onCancelar: () -> Unit
) {
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val transformacion = if (visible) VisualTransformation.None else PasswordVisualTransformation()

    @Composable
    fun Campo(valor: String, etiqueta: String, onCambio: (String) -> Unit) {
        OutlinedTextField(
            value = valor,
            onValueChange = { if (it.length <= 100) onCambio(it) },
            label = { Text(t(etiqueta)) },
            singleLine = true,
            visualTransformation = transformacion,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
    }

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text(t("Cambiar contraseña")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(actual, "Contraseña actual") { actual = it }
                Campo(nueva, "Nueva contraseña (mín. 6)") { nueva = it }
                Campo(confirmar, "Repite la nueva contraseña") { confirmar = it }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { visible = !visible }.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t(if (visible) t("Ocultar contraseñas") else t("Mostrar contraseñas")), fontSize = 13.sp, color = TextMuted)
                }
                error?.let { Text(t(it), color = AccentRed, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(actual, nueva, confirmar) }, enabled = !guardando) {
                Text(t(if (guardando) t("Guardando...") else t("Guardar")))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !guardando) { Text(t("Cancelar")) } }
    )
}
