package com.ssoma.app.presentation.notificaciones

import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BlueSoftBackground
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.NotificacionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesScreen(
    viewModel: NotificacionesViewModel,
    onNavigateBack: () -> Unit,
    onAbrirReporte: (origen: String, id: Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Notificaciones"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Atrás"))
                    }
                },
                actions = {
                    if (uiState.noLeidas > 0) {
                        IconButton(onClick = viewModel::marcarTodas) {
                            Icon(Icons.Default.DoneAll, contentDescription = t("Marcar todas como leídas"))
                        }
                    }
                    IconButton(onClick = viewModel::cargar, enabled = !uiState.cargando) {
                        Icon(Icons.Default.Refresh, contentDescription = t("Actualizar"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        containerColor = SurfaceGray
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BluePrimary)
            }

            uiState.error?.let { mensaje ->
                BannerError(mensaje, modifier = Modifier.padding(16.dp), onClick = viewModel::cargar)
            }

            if (!uiState.cargando && uiState.error == null && uiState.notificaciones.isEmpty()) {
                SinNotificaciones()
            } else {
                if (uiState.noLeidas > 0) {
                    Text(
                        text = t(if (uiState.noLeidas == 1) t("1 sin leer") else t("${uiState.noLeidas} sin leer")),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BluePrimary,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp)
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.notificaciones, key = { it.id }) { notificacion ->
                        TarjetaNotificacion(
                            notificacion = notificacion,
                            onClick = {
                                viewModel.marcarLeida(notificacion)
                                val origen = notificacion.origen
                                val id = notificacion.refId
                                if (origen != null && id != null) onAbrirReporte(origen, id)
                            }
                        )
                    }
                }
            }
        }
    }
}

// Ícono según el tipo de aviso, deducido del título que arma el backend
private fun iconoDe(n: NotificacionDto): Pair<ImageVector, Color> = when {
    n.titulo.contains("aprobado", ignoreCase = true) -> Icons.Default.CheckCircle to AccentGreen
    n.titulo.contains("devuelto", ignoreCase = true) -> Icons.Default.Undo to AccentOrange
    n.origen == "INCIDENTE" -> Icons.Default.Warning to AccentRed
    else -> Icons.Default.Description to BluePrimary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TarjetaNotificacion(notificacion: NotificacionDto, onClick: () -> Unit) {
    val (icono, color) = iconoDe(notificacion)
    val fecha = Fechas.parseIso(notificacion.creadoEn)?.let { Fechas.fechaHora(it) } ?: notificacion.creadoEn
    val noLeida = !notificacion.leida

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        // Las no leídas resaltan con fondo celeste, como en las apps de mensajería
        colors = CardDefaults.cardColors(containerColor = if (noLeida) BlueSoftBackground else Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    t(notificacion.titulo),
                    fontSize = 14.sp,
                    fontWeight = if (noLeida) FontWeight.Bold else FontWeight.Medium,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(t(notificacion.mensaje), fontSize = 13.sp, color = TextDark.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(t(fecha), fontSize = 11.sp, color = TextMuted)
            }
            if (noLeida) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(BluePrimary)
                )
            }
        }
    }
}

@Composable
private fun SinNotificaciones() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.NotificationsNone,
            contentDescription = null,
            tint = TextMuted.copy(alpha = 0.6f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(t("No tienes notificaciones"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            t("Aquí verás los incidentes nuevos y cuando aprueben o devuelvan tus reportes."),
            fontSize = 13.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}
