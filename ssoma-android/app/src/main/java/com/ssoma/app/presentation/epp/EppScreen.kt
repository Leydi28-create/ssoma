package com.ssoma.app.presentation.epp

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.ssoma.app.R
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
import kotlinx.coroutines.launch

// Ícono a color de cada elemento de EPP, como en el diseño (res/drawable/ic_epp_*.xml)
private val ICONOS_EPP: Map<String, Int> = mapOf(
    "Casco de seguridad" to R.drawable.ic_epp_casco,
    "Guantes" to R.drawable.ic_epp_guantes,
    "Chaleco reflectivo" to R.drawable.ic_epp_chaleco,
    "Arnés de seguridad" to R.drawable.ic_epp_arnes,
    "Calzado de seguridad" to R.drawable.ic_epp_calzado
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EppScreen(
    viewModel: EppViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tomarFoto = rememberCapturaFoto(onFoto = viewModel::setFoto)

    // GPS opcional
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
            val mensaje = if (inspeccion.estado == "APROBADO") "Control de EPP aprobado"
            else t("Control de EPP registrado: queda en revisión por EPP incompleto")
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("EPP - Checklist"), fontWeight = FontWeight.Bold) },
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
            TrabajadorSelector(
                trabajador = uiState.trabajador,
                buscando = uiState.buscandoTrabajador,
                onCodigo = viewModel::buscarTrabajador,
                onQuitar = viewModel::quitarTrabajador,
                onError = viewModel::mostrarError
            )

            Spacer(modifier = Modifier.height(16.dp))

            TarjetaBlanca {
                uiState.checklist.forEachIndexed { index, item ->
                    val icono = ICONOS_EPP[item.item]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.alternarItem(index) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icono != null) {
                            // Sin tint: el ícono ya trae sus colores
                            Image(painter = painterResource(icono), contentDescription = null, modifier = Modifier.size(36.dp))
                        } else {
                            Icon(Icons.Default.Engineering, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(36.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(t(item.item), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
                        CasillaCumple(cumple = item.cumple)
                    }
                    if (index < uiState.checklist.lastIndex) HorizontalDivider(color = BorderGray)
                }
            }

            val faltantes = uiState.checklist.count { !it.cumple }
            if (faltantes > 0) {
                Text(
                    t("Falta $faltantes elemento(s): la inspección quedará en revisión"),
                    fontSize = 12.sp,
                    color = AccentOrange,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            SeccionTitulo(t("Foto de evidencia"))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Superficie)
                        .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                        .clickable { tomarFoto() },
                    contentAlignment = Alignment.Center
                ) {
                    val foto = uiState.foto
                    if (foto != null) {
                        Image(
                            bitmap = foto.asImageBitmap(),
                            contentDescription = t("Foto de evidencia"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(t("Sin foto"), fontSize = 13.sp, color = TextDark.copy(alpha = 0.4f))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(width = 90.dp, height = 150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BlueSoftBackground)
                        .clickable { tomarFoto() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = t("Tomar foto"), tint = BluePrimary, modifier = Modifier.size(32.dp))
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

// Casilla verde con ✓ si cumple, roja con ✗ si no
@Composable
private fun CasillaCumple(cumple: Boolean) {
    val color = if (cumple) AccentGreen else AccentRed
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (cumple) Icons.Default.Check else Icons.Default.Close,
            contentDescription = if (cumple) t("Cumple") else t("No cumple"),
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
