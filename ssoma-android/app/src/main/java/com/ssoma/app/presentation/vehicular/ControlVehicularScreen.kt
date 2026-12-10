package com.ssoma.app.presentation.vehicular

import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.location.LocationHelper
import com.ssoma.app.core.media.rememberCapturaFoto
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.SeccionTitulo
import com.ssoma.app.core.ui.components.TarjetaBlanca
import com.ssoma.app.core.ui.components.TrabajadorSelector
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BlueSoftBackground
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlVehicularScreen(
    viewModel: ControlVehicularViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tomarFoto = rememberCapturaFoto(onFoto = viewModel::agregarFoto)

    // GPS opcional: ubica el punto de control si hay permiso
    LaunchedEffect(Unit) {
        if (LocationHelper.tienePermiso(context)) {
            scope.launch {
                val ubicacion = runCatching { LocationHelper.obtenerUbicacion(context) }.getOrNull()
                viewModel.setUbicacion(ubicacion?.latitude, ubicacion?.longitude)
            }
        }
    }

    LaunchedEffect(uiState.guardadoOffline) {
        if (uiState.guardadoOffline) {
            Toast.makeText(context, t("Sin conexión: guardado en el celular. Se enviará solo al volver la conexión."), Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.guardado) {
        uiState.guardado?.let { inspeccion ->
            val mensaje = if (inspeccion.estado == "APROBADO") "Control vehicular aprobado"
            else t("Control vehicular registrado: queda en revisión por desvíos pendientes")
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Control Vehicular"), fontWeight = FontWeight.Bold) },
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
                .padding(16.dp)
        ) {
            Text(t("Registro de vigías"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            TrabajadorSelector(
                trabajador = uiState.vigia,
                buscando = uiState.buscandoVigia,
                onCodigo = viewModel::buscarVigia,
                onQuitar = viewModel::quitarVigia,
                onError = viewModel::mostrarError,
                rol = "vigía"
            )
            uiState.horaVigia?.let { hora ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        t("Vigía de seguridad · registrado ${Fechas.hora(hora)}"),
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Chip("Activo", AccentGreen)
                }
            }

            SeccionTitulo(t("Inspección de desvíos"))
            TarjetaBlanca {
                uiState.desvios.forEachIndexed { index, desvio ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.alternarDesvio(index) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (desvio.cumple) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (desvio.cumple) AccentGreen else AccentRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(t(desvio.item), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
                        if (desvio.cumple) Chip(t("Verificado"), AccentGreen) else Chip("Pendiente", AccentRed)
                    }
                    if (index < uiState.desvios.lastIndex) HorizontalDivider(color = BorderGray)
                }
            }
            val pendientes = uiState.desvios.count { !it.cumple }
            Text(
                if (pendientes > 0) t("Toca un desvío para marcarlo como verificado. Con $pendientes pendiente(s) quedará en revisión.")
                else t("Todos los desvíos verificados: el control se aprobará automáticamente."),
                fontSize = 12.sp,
                color = if (pendientes > 0) AccentOrange else AccentGreen,
                modifier = Modifier.padding(top = 6.dp)
            )

            SeccionTitulo(t("Fotos de señalización (${uiState.fotos.size}/$MAX_FOTOS_VEHICULAR)"))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                uiState.fotos.forEachIndexed { index, foto ->
                    Box(modifier = Modifier.size(86.dp)) {
                        Image(
                            bitmap = foto.asImageBitmap(),
                            contentDescription = t("Foto ${index + 1}"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .clickable { viewModel.quitarFoto(index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = t("Quitar foto"), tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                if (uiState.fotos.size < MAX_FOTOS_VEHICULAR) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlueSoftBackground)
                            .clickable { tomarFoto() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = t("Agregar foto"), tint = BluePrimary, modifier = Modifier.size(30.dp))
                    }
                }
            }

            uiState.error?.let { mensaje ->
                Spacer(modifier = Modifier.height(16.dp))
                BannerError(mensaje, onClick = viewModel::limpiarError)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = viewModel::guardar,
                enabled = !uiState.guardando,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
            ) {
                if (uiState.guardando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(t("Guardar"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Etiqueta redondeada de color suave, como "Verificado" / "Pendiente" del diseño
@Composable
private fun Chip(texto: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(t(texto), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}
