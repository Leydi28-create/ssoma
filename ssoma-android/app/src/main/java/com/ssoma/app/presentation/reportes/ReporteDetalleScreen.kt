package com.ssoma.app.presentation.reportes

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ssoma.app.SSOMAApp
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.CargadorImagenes
import com.ssoma.app.core.ui.components.ImagenRemota
import com.ssoma.app.core.ui.components.SeccionTitulo
import com.ssoma.app.core.ui.components.TarjetaBlanca
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentOrange
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.ChecklistItemDto
import com.ssoma.app.data.model.EvidenciaDto
import com.ssoma.app.data.model.IncidenteDto
import com.ssoma.app.data.model.InspeccionDto

private val TITULOS_INSPECCION = mapOf(
    "ZANJA" to "Inspección de zanja",
    "ESPACIO_CONFINADO" to "Control de espacio confinado",
    "EPP" to "Control de EPP",
    "VEHICULAR" to "Control vehicular"
)

private fun fechaLegible(iso: String?): String =
    Fechas.parseIso(iso)?.let { Fechas.fechaHora(it) } ?: (iso ?: "-")

// Gson convierte los números de "datos" en Double: 2.0 -> "2", 3.5 -> "3.5"
private fun numero(valor: Any?): String? = when (valor) {
    is Double -> if (valor % 1.0 == 0.0) valor.toLong().toString() else valor.toString()
    null -> null
    else -> valor.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReporteDetalleScreen(
    viewModel: ReporteDetalleViewModel,
    // estadoCambiado = true para que la lista se recargue al volver
    onNavigateBack: (estadoCambiado: Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val volver = { onNavigateBack(uiState.estadoCambiado) }
    BackHandler(onBack = volver)

    val rol = remember { SSOMAApp.instance.sessionManager.getUser()?.rol }
    var fotoAmpliada by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Detalle del reporte"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = volver) {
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
            val inspeccion = uiState.inspeccion
            val incidente = uiState.incidente

            when {
                uiState.cargando -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BluePrimary)
                }
                inspeccion != null -> DetalleInspeccion(inspeccion, onFoto = { fotoAmpliada = it })
                incidente != null -> DetalleIncidente(incidente, onFoto = { fotoAmpliada = it })
            }

            uiState.error?.let { mensaje ->
                Spacer(modifier = Modifier.height(16.dp))
                BannerError(mensaje, onClick = if (inspeccion == null && incidente == null) viewModel::cargar else viewModel::limpiarError)
            }

            // Aprobar / devolver a revisión: solo admin y jefe de seguridad
            val estado = uiState.estado
            if (estado != null && rol in ROLES_APROBACION) {
                Spacer(modifier = Modifier.height(20.dp))
                val aprobado = estado == "APROBADO"
                Button(
                    onClick = viewModel::alternarEstado,
                    enabled = !uiState.cambiandoEstado,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (aprobado) AccentOrange else AccentGreen)
                ) {
                    if (uiState.cambiandoEstado) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(t(if (aprobado) t("Devolver a revisión") else t("Aprobar")), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    fotoAmpliada?.let { ruta -> VisorFoto(ruta, onCerrar = { fotoAmpliada = null }) }
}

// ---------- Inspecciones ----------

@Composable
private fun DetalleInspeccion(i: InspeccionDto, onFoto: (String) -> Unit) {
    Encabezado(
        tipo = i.tipo,
        titulo = TITULOS_INSPECCION[i.tipo] ?: i.tipo,
        estado = i.estado,
        fecha = i.creadoEn,
        obra = i.obra?.nombre,
        usuario = i.usuario?.nombre,
        lat = i.lat,
        lng = i.lng
    )

    when (i.tipo) {
        "ZANJA" -> {
            SeccionTitulo(t("Datos de la inspección"))
            TarjetaBlanca {
                Dato("Profundidad", numero(i.datos?.get("profundidad"))?.let { "$it m" } ?: "-")
            }
            Checklist("Checklist de seguridad", i.checklist.orEmpty(), "Cumple", "No cumple")
            i.firma?.let { Firma(it) }
        }

        "ESPACIO_CONFINADO" -> {
            SeccionTitulo(t("Registro de ingreso"))
            TarjetaBlanca {
                Dato("Trabajador", i.trabajador?.nombre ?: "-")
                Dato("Lugar", i.datos?.get("lugar")?.toString() ?: "-")
                val gas = i.medicionGas
                if (gas != null) {
                    val ingreso = Fechas.parseIso(gas.horaIngreso)
                    val salida = Fechas.parseIso(gas.horaSalida)
                    Dato(t("Hora de ingreso"), ingreso?.let { Fechas.fechaHora(it) } ?: "-")
                    Dato("Hora de salida", salida?.let { Fechas.fechaHora(it) } ?: t("Aún dentro"))
                    if (ingreso != null && salida != null) Dato(t("Tiempo de permanencia"), Fechas.duracion(salida - ingreso))
                }
            }
            i.medicionGas?.let { gas ->
                SeccionTitulo(t("Mediciones de gases"))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TarjetaGas("H₂S", "${numero(gas.h2s)} ppm", Modifier.weight(1f))
                    TarjetaGas("O₂", "${numero(gas.o2)} %", Modifier.weight(1f))
                    TarjetaGas("Explosividad", "${numero(gas.lel)} % LEL", Modifier.weight(1f))
                }
            }
        }

        "EPP" -> {
            SeccionTitulo(t("Trabajador"))
            TarjetaBlanca {
                Dato("Nombre", i.trabajador?.nombre ?: "-")
                Dato("Área", i.trabajador?.area ?: "-")
            }
            Checklist("Equipo de protección", i.checklist.orEmpty(), "Cumple", "Falta")
        }

        "VEHICULAR" -> {
            SeccionTitulo(t("Vigía"))
            TarjetaBlanca {
                Dato("Nombre", i.trabajador?.nombre ?: "-")
                Dato("Área", i.trabajador?.area ?: "-")
            }
            Checklist("Inspección de desvíos", i.checklist.orEmpty(), "Verificado", "Pendiente")
        }
    }

    i.observaciones?.takeIf { it.isNotBlank() }?.let { Observaciones(it) }

    val titulo = if (i.tipo == "VEHICULAR") "Fotos de señalización" else t("Fotos de evidencia")
    Fotos(titulo, i.evidencias.orEmpty(), onFoto)
}

// ---------- Incidentes ----------

@Composable
private fun DetalleIncidente(x: IncidenteDto, onFoto: (String) -> Unit) {
    Encabezado(
        tipo = "INCIDENTE",
        titulo = if (x.tipo == "ACCIDENTE") t("Accidente") else t("Casi accidente"),
        estado = x.estado,
        fecha = x.fecha,
        obra = x.obra?.nombre,
        usuario = x.usuario?.nombre,
        lat = x.lat,
        lng = x.lng
    )

    SeccionTitulo(t("Datos del incidente"))
    TarjetaBlanca {
        Dato("Tipo", x.categoria ?: "-")
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Gravedad"), fontSize = 13.sp, color = TextMuted, modifier = Modifier.weight(1f))
            val (texto, color) = when (x.gravedad) {
                "LEVE" -> t("Leve") to AccentGreen
                "MODERADO" -> t("Moderado") to AccentOrange
                else -> t("Severo") to AccentRed
            }
            Etiqueta(texto, color)
        }
    }

    SeccionTitulo(t("Descripción"))
    TarjetaBlanca {
        Text(t(x.descripcion), fontSize = 14.sp, color = TextDark)
    }

    // Clima guardado por el servidor a la hora del incidente (para la investigación)
    x.clima?.let { c ->
        SeccionTitulo(t("Clima al momento del incidente"))
        TarjetaBlanca {
            val hora = Fechas.parseIso(c.hora)?.let { Fechas.hora(it) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    "${c.temperatura?.let { "%.1f".format(it) } ?: "-"}°C",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(t(c.descripcion ?: "-"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    if (hora != null) Text(t("Registrado a las $hora"), fontSize = 12.sp, color = TextMuted)
                }
            }
            HorizontalDivider(color = BorderGray)
            fun n(v: Double?) = v?.let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.1f".format(it) } ?: "-"
            Dato("Sensación térmica", "${n(c.sensacion)}°")
            Dato("Viento / ráfagas", "${n(c.viento)} / ${n(c.rafagas)} km/h")
            Dato("Lluvia", "${n(c.precipitacion)} mm")
            Dato("Humedad", "${n(c.humedad)}%")
            Dato("Índice UV", n(c.uv))
        }
    }

    Fotos("Fotos del incidente", x.evidencias.orEmpty(), onFoto)
}

// ---------- Piezas comunes ----------

@Composable
private fun Encabezado(
    tipo: String,
    titulo: String,
    estado: String,
    fecha: String?,
    obra: String?,
    usuario: String?,
    lat: Double?,
    lng: Double?
) {
    val (icono, color) = ICONOS_TIPO[tipo] ?: (Icons.Default.Description to BluePrimary)
    TarjetaBlanca {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(t(titulo), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text(t(fechaLegible(fecha)), fontSize = 12.sp, color = TextMuted)
            }
            ChipEstado(estado)
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = BorderGray)
        Spacer(modifier = Modifier.height(4.dp))
        Dato("Obra", obra ?: "-")
        Dato("Registrado por", usuario ?: "-")
        Dato(
            "Ubicación (GPS)",
            if (lat != null && lng != null) String.format(java.util.Locale.US, "%.5f, %.5f", lat, lng) else t("Sin GPS")
        )
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(t(etiqueta), fontSize = 13.sp, color = TextMuted, modifier = Modifier.weight(1f))
        Text(t(valor), fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Etiqueta(texto: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(t(texto), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun Checklist(titulo: String, items: List<ChecklistItemDto>, textoSi: String, textoNo: String) {
    if (items.isEmpty()) return
    SeccionTitulo(titulo)
    TarjetaBlanca {
        items.forEachIndexed { index, item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (item.cumple) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (item.cumple) AccentGreen else AccentRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(t(item.item), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
                if (item.cumple) Etiqueta(textoSi, AccentGreen) else Etiqueta(textoNo, AccentRed)
            }
            if (index < items.lastIndex) HorizontalDivider(color = BorderGray)
        }
    }
}

@Composable
private fun TarjetaGas(nombre: String, valor: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(t(nombre), fontSize = 12.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(t(valor), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BluePrimary)
        }
    }
}

@Composable
private fun Firma(dataUrl: String) {
    val bitmap = remember(dataUrl) { CargadorImagenes.desdeDataUrl(dataUrl) } ?: return
    SeccionTitulo(t("Firma del supervisor"))
    TarjetaBlanca {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = t("Firma del supervisor"),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(120.dp)
        )
    }
}

@Composable
private fun Observaciones(texto: String) {
    SeccionTitulo(t("Observaciones"))
    TarjetaBlanca {
        Text(t(texto), fontSize = 14.sp, color = TextDark)
    }
}

@Composable
private fun Fotos(titulo: String, evidencias: List<EvidenciaDto>, onFoto: (String) -> Unit) {
    if (evidencias.isEmpty()) return
    SeccionTitulo("$titulo (${evidencias.size})")
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        evidencias.forEach { evidencia ->
            ImagenRemota(
                ruta = evidencia.url,
                contentDescription = t("Foto de evidencia"),
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onFoto(evidencia.url) }
            )
        }
    }
    Text(t("Toca una foto para verla en grande"), fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(top = 4.dp))
}

// Foto a pantalla completa sobre fondo negro
@Composable
private fun VisorFoto(ruta: String, onCerrar: () -> Unit) {
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            ImagenRemota(
                ruta = ruta,
                contentDescription = t("Foto ampliada"),
                contentScale = ContentScale.Fit,
                fondo = Color.Black,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onCerrar,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Close, contentDescription = t("Cerrar"), tint = Color.White)
            }
        }
    }
}
