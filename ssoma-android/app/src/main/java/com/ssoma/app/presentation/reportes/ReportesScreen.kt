package com.ssoma.app.presentation.reportes

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terrain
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.offline.ReportePendiente
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.ReporteDto

// Mismo ícono y color que el módulo en el menú principal
internal val ICONOS_TIPO: Map<String, Pair<ImageVector, Color>> = mapOf(
    "ZANJA" to (Icons.Default.Terrain to Color(0xFF1259D6)),
    "ESPACIO_CONFINADO" to (Icons.Default.MeetingRoom to Color(0xFF0E8FB8)),
    "EPP" to (Icons.Default.HealthAndSafety to Color(0xFF15A04F)),
    "VEHICULAR" to (Icons.Default.LocalShipping to Color(0xFFF06A0F)),
    "INCIDENTE" to (Icons.Default.Warning to Color(0xFFE5383B))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesScreen(
    viewModel: ReportesViewModel,
    onNavigateBack: () -> Unit,
    onAbrir: (ReporteDto) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Mis reportes"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Atrás"))
                    }
                },
                actions = {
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
            // Pestañas de filtro (se desplazan de lado si no caben)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Superficie)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FILTROS_REPORTE.forEach { (etiqueta, tipo) ->
                    val seleccionado = uiState.filtro == tipo
                    FilterChip(
                        selected = seleccionado,
                        onClick = { viewModel.cambiarFiltro(tipo) },
                        label = { Text(t(etiqueta), fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BluePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (uiState.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BluePrimary)
            }

            // Sin conexión con pendientes, el error largo de conexión se reemplaza por el aviso offline
            uiState.error?.takeUnless { uiState.pendientes.isNotEmpty() }?.let { mensaje ->
                BannerError(mensaje, modifier = Modifier.padding(16.dp), onClick = viewModel::cargar)
            }

            if (uiState.desdeCopiaLocal || (uiState.error != null && uiState.pendientes.isNotEmpty())) {
                AvisoSinConexion()
            }

            var pendienteElegido by remember { mutableStateOf<ReportePendiente?>(null) }

            if (!uiState.cargando && uiState.error == null && uiState.reportes.isEmpty() && uiState.pendientes.isEmpty()) {
                SinReportes()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.pendientes.isNotEmpty()) {
                        item(key = "titulo-pendientes") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    t("Pendientes de envío (${uiState.pendientes.size})"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentOrange,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::enviarAhora) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Enviar ahora"), fontSize = 13.sp)
                                }
                            }
                        }
                        items(uiState.pendientes, key = { "pendiente-${it.id}" }) { pendiente ->
                            TarjetaPendiente(pendiente, onClick = { pendienteElegido = pendiente })
                        }
                        if (uiState.reportes.isNotEmpty()) {
                            item(key = "titulo-enviados") {
                                Text(t("Enviados"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            }
                        }
                    }
                    items(uiState.reportes, key = { "${it.origen}-${it.id}" }) { reporte ->
                        TarjetaReporte(reporte, onClick = { onAbrir(reporte) })
                    }
                }
            }

            pendienteElegido?.let { pendiente ->
                DialogoPendiente(
                    pendiente = pendiente,
                    onEnviar = {
                        pendienteElegido = null
                        viewModel.enviarAhora()
                    },
                    onDescartar = {
                        pendienteElegido = null
                        viewModel.descartar(pendiente.id)
                    },
                    onCerrar = { pendienteElegido = null }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TarjetaReporte(reporte: ReporteDto, onClick: () -> Unit) {
    val (icono, color) = ICONOS_TIPO[reporte.tipo] ?: (Icons.Default.Description to BluePrimary)
    val fecha = Fechas.parseIso(reporte.fecha)?.let { Fechas.fechaHora(it) } ?: reporte.fecha

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    t(reporte.titulo),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(t(fecha), fontSize = 12.sp, color = TextMuted)
                reporte.resumen?.let {
                    Text(t(it), fontSize = 12.sp, color = TextDark.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Quién lo registró: útil cuando el admin o jefe de seguridad ve los reportes de todos
                val pie = listOfNotNull(reporte.obra, reporte.usuario).joinToString(" · ")
                if (pie.isNotEmpty()) {
                    Text(t(pie), fontSize = 11.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                ChipEstado(reporte.estado)
                if (reporte.evidencias > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = t("Fotos"), tint = TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${reporte.evidencias}", fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChipEstado(estado: String) {
    val aprobado = estado == "APROBADO"
    val color = if (aprobado) AccentGreen else AccentOrange
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(t(if (aprobado) t("Aprobado") else t("En revisión")), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun AvisoSinConexion() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AccentOrange.copy(alpha = 0.12f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CloudOff, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            t("Sin conexión. Se muestra la última información guardada en el celular."),
            fontSize = 12.sp,
            color = TextDark
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TarjetaPendiente(pendiente: ReportePendiente, onClick: () -> Unit) {
    val (icono, color) = ICONOS_TIPO[pendiente.tipo] ?: (Icons.Default.Description to BluePrimary)
    val rechazado = pendiente.error != null
    val colorEstado = if (rechazado) AccentRed else AccentOrange

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(t(pendiente.titulo), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t(Fechas.fechaHora(pendiente.fecha)), fontSize = 12.sp, color = TextMuted)
                pendiente.resumen?.let {
                    Text(t(it), fontSize = 12.sp, color = TextDark.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorEstado.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    t(if (rechazado) t("Rechazado") else t("Pendiente de envío")),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorEstado
                )
            }
        }
    }
}

@Composable
private fun DialogoPendiente(
    pendiente: ReportePendiente,
    onEnviar: () -> Unit,
    onDescartar: () -> Unit,
    onCerrar: () -> Unit
) {
    var confirmarDescarte by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(t(pendiente.titulo)) },
        text = {
            Column {
                Text(t("Guardado en el celular el ${Fechas.fechaHora(pendiente.fecha)}."), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (pendiente.error != null) {
                    Text(t("El servidor no lo aceptó:"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AccentRed)
                    Text(t(pendiente.error), fontSize = 13.sp, color = AccentRed)
                } else {
                    Text(t("Se enviará solo cuando vuelva la conexión con el servidor."), fontSize = 13.sp, color = TextMuted)
                }
                if (confirmarDescarte) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        t("¿Seguro? El reporte se borrará del celular y no se podrá recuperar."),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentRed
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onEnviar, colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)) {
                Text(t(if (pendiente.error != null) t("Reintentar") else t("Enviar ahora")))
            }
        },
        dismissButton = {
            TextButton(onClick = { if (confirmarDescarte) onDescartar() else confirmarDescarte = true }) {
                Text(t(if (confirmarDescarte) t("Sí, descartar") else t("Descartar")), color = AccentRed)
            }
        }
    )
}

@Composable
private fun SinReportes() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            t("Aún no hay reportes de este tipo"),
            fontSize = 14.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}
