package com.ssoma.app.presentation.mapa

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.ssoma.app.core.location.LocationHelper
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.MapaDto
import com.ssoma.app.data.model.ZonaMapaDto
import kotlinx.coroutines.launch

// Colores de la leyenda, como en el diseño
private val COLOR_PERSONAL = Color(0xFF2F7BFF)
private val COLOR_INCIDENTE = Color(0xFFE5383B)
private val COLOR_RIESGO = Color(0xFFF06A0F)
private val COLOR_SEGURA = Color(0xFF16A34A)
private val COLOR_YO = Color(0xFF0A2A66)

private val LIMA = LatLng(-12.0464, -77.0428) // centro inicial, hasta que lleguen los datos
private const val ANIMACION_MS = 600
private val CENTRO = Offset(0.5f, 0.5f)       // los puntos se anclan por su centro
private val ARRIBA_CENTRO = Offset(0.5f, 0f)  // el globo sale encima del punto

private val GRAVEDAD_TEXTO = mapOf("LEVE" to "Leve", "MODERADO" to "Moderado", "SEVERO" to "Severo")
private val ACTIVIDAD_TEXTO = mapOf(
    "ZANJA" to "Inspección de zanja",
    "ESPACIO_CONFINADO" to "Espacio confinado",
    "EPP" to "Control de EPP",
    "VEHICULAR" to "Vigía (control vehicular)"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaScreen(
    viewModel: MapaViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val densidad = LocalDensity.current
    val scope = rememberCoroutineScope()
    var leyendaAbierta by remember { mutableStateOf(true) }

    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LIMA, 16f)
    }
    var mapaListo by remember { mutableStateOf(false) }
    // Alto del panel inferior (errores + leyenda): el mapa lo usa como margen para que
    // el logo de Google quede visible y el encuadre no quede tapado por la leyenda
    var altoPanelInferior by remember { mutableIntStateOf(0) }

    fun leerUbicacion() {
        scope.launch {
            val ubicacion = runCatching { LocationHelper.obtenerUbicacion(context) }.getOrNull()
            if (ubicacion != null) viewModel.setMiUbicacion(ubicacion.latitude, ubicacion.longitude)
            else viewModel.mostrarError(t("No se pudo obtener tu ubicación. Revisa que el GPS esté activado."))
        }
    }

    val permisoUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) leerUbicacion()
        else viewModel.mostrarError(t("Se necesita el permiso de ubicación para mostrar dónde estás"))
    }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    // Encuadre: a mi ubicación si la pedí; si no, a todos los puntos; si no hay puntos, a la obra.
    // Espera a que el mapa cargue: antes de eso newLatLngBounds no conoce el tamaño de la vista.
    LaunchedEffect(uiState.encuadre, mapaListo) {
        if (uiState.encuadre == 0 || !mapaListo) return@LaunchedEffect
        runCatching { encuadrar(camara, uiState, context) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Mapa de la obra"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Atrás"))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.cargar() }, enabled = !uiState.cargando) {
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
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            MapaGoogle(
                camara = camara,
                estado = uiState,
                viewModel = viewModel,
                margenInferior = with(densidad) { altoPanelInferior.toDp() },
                onMapaListo = { mapaListo = true }
            )

            if (uiState.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter), color = BluePrimary)
            }

            // Nombre de la obra (arriba a la izquierda)
            uiState.mapa?.obra?.let { obra ->
                Text(
                    t(obra.nombre),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .shadow(3.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Superficie)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            // Botones: mi ubicación, acercar, alejar
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotonMapa(Icons.Default.MyLocation, "Mi ubicación") {
                    if (LocationHelper.tienePermiso(context)) leerUbicacion()
                    else permisoUbicacion.launch(LocationHelper.PERMISOS)
                }
                BotonMapa(Icons.Default.Add, t("Acercar")) {
                    scope.launch { runCatching { camara.animate(CameraUpdateFactory.zoomIn(), 300) } }
                }
                BotonMapa(Icons.Default.Remove, "Alejar") {
                    scope.launch { runCatching { camara.animate(CameraUpdateFactory.zoomOut(), 300) } }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { altoPanelInferior = it.height }
                    .padding(12.dp)
            ) {
                uiState.error?.let { mensaje ->
                    BannerError(mensaje, onClick = {
                        viewModel.limpiarError()
                        if (uiState.mapa == null) viewModel.cargar(encuadrar = true)
                    })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (leyendaAbierta) {
                    Leyenda(
                        mapa = uiState.mapa,
                        capas = uiState.capasVisibles,
                        puedeEditarZonas = viewModel.puedeEditarZonas,
                        onAlternar = viewModel::alternarCapa,
                        onCerrar = { leyendaAbierta = false }
                    )
                } else {
                    SmallFloatingActionButton(
                        onClick = { leyendaAbierta = true },
                        containerColor = Superficie,
                        contentColor = BluePrimary
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = t("Puntos de interés"))
                    }
                }
            }
        }
    }

    uiState.nuevaZonaEn?.let {
        NuevaZonaDialog(
            guardando = uiState.guardandoZona,
            onGuardar = viewModel::crearZona,
            onCancelar = viewModel::cancelarNuevaZona
        )
    }

    uiState.zonaSeleccionada?.let { zona ->
        ZonaDialog(
            zona = zona,
            puedeEliminar = viewModel.puedeEditarZonas,
            eliminando = uiState.guardandoZona,
            onEliminar = { viewModel.eliminarZona(zona) },
            onCerrar = { viewModel.seleccionarZona(null) }
        )
    }
}

// Mapa de Google con los puntos de interés: zonas (círculos), incidentes, personal y mi ubicación.
// Tocar un punto abre su globo (título + detalle) y tocar el mapa lo cierra;
// mantener presionado crea una zona (solo admin/jefe, lo valida el ViewModel).
@Composable
private fun MapaGoogle(
    camara: CameraPositionState,
    estado: MapaUiState,
    viewModel: MapaViewModel,
    margenInferior: Dp,
    onMapaListo: () -> Unit
) {
    val context = LocalContext.current
    val propiedades = remember { MapProperties(minZoomPreference = 4f, maxZoomPreference = 19f) }
    val controles = remember {
        MapUiSettings(
            zoomControlsEnabled = false, // usamos nuestros propios botones
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = camara,
        properties = propiedades,
        uiSettings = controles,
        contentPadding = PaddingValues(bottom = margenInferior),
        onMapLoaded = onMapaListo,
        onMapLongClick = { p -> viewModel.pedirNuevaZona(p.latitude, p.longitude) }
    ) {
        // Los íconos se crean aquí dentro: BitmapDescriptorFactory exige que el mapa ya esté inicializado
        val iconoPersonal = remember { puntoDeColor(context, COLOR_PERSONAL) }
        val iconoIncidente = remember { puntoDeColor(context, COLOR_INCIDENTE) }
        val iconoYo = remember { puntoDeColor(context, COLOR_YO, tamanoDp = 18) }

        val mapa = estado.mapa
        val capas = estado.capasVisibles
        if (mapa != null) {
            // Zonas con zIndex bajo para que queden debajo de los marcadores
            mapa.zonas.forEach { zona ->
                val riesgo = zona.tipo == "RIESGO"
                if ((riesgo && CapaMapa.ZONAS_RIESGO !in capas) || (!riesgo && CapaMapa.AREAS_SEGURAS !in capas)) return@forEach
                val color = if (riesgo) COLOR_RIESGO else COLOR_SEGURA
                key("zona", zona.id, zona.lat, zona.lng, zona.radio) {
                    Circle(
                        center = LatLng(zona.lat, zona.lng),
                        radius = zona.radio,
                        fillColor = color.copy(alpha = 0.25f),
                        strokeColor = color,
                        strokeWidth = 4f,
                        clickable = true,
                        zIndex = 0f,
                        onClick = { viewModel.seleccionarZona(zona) }
                    )
                }
            }

            if (CapaMapa.INCIDENTES in capas) {
                mapa.incidentes.forEachIndexed { i, inc ->
                    key("incidente", i, inc.lat, inc.lng) {
                        val fecha = Fechas.parseIso(inc.fecha)?.let { Fechas.fechaHora(it) } ?: ""
                        Marker(
                            state = remember { MarkerState(LatLng(inc.lat, inc.lng)) },
                            icon = iconoIncidente,
                            anchor = CENTRO,
                            infoWindowAnchor = ARRIBA_CENTRO,
                            title = if (inc.tipo == "ACCIDENTE") "Accidente" else t("Casi accidente"),
                            snippet = listOfNotNull(inc.categoria, GRAVEDAD_TEXTO[inc.gravedad], fecha).joinToString(" · "),
                            zIndex = 1f
                        )
                    }
                }
            }

            if (CapaMapa.PERSONAL in capas) {
                mapa.personal.forEachIndexed { i, p ->
                    key("personal", i, p.lat, p.lng) {
                        val hora = Fechas.parseIso(p.ultimaVez)?.let { Fechas.hora(it) } ?: ""
                        val actividad = if (p.dentroConfinado) t("DENTRO de espacio confinado") else ACTIVIDAD_TEXTO[p.actividad]
                        Marker(
                            state = remember { MarkerState(LatLng(p.lat, p.lng)) },
                            icon = iconoPersonal,
                            anchor = CENTRO,
                            infoWindowAnchor = ARRIBA_CENTRO,
                            title = p.nombre,
                            snippet = listOfNotNull(p.area, actividad, "Visto a las $hora").joinToString(" · "),
                            zIndex = 2f
                        )
                    }
                }
            }
        }

        estado.miUbicacion?.let { yo ->
            key("yo", yo.lat, yo.lng) {
                Marker(
                    state = remember { MarkerState(LatLng(yo.lat, yo.lng)) },
                    icon = iconoYo,
                    anchor = CENTRO,
                    infoWindowAnchor = ARRIBA_CENTRO,
                    title = t("Tú estás aquí"),
                    zIndex = 3f
                )
            }
        }
    }
}

// Punto redondo de color con borde blanco para los marcadores
private fun puntoDeColor(context: Context, color: Color, tamanoDp: Int = 22): BitmapDescriptor {
    val densidad = context.resources.displayMetrics.density
    val px = (tamanoDp * densidad).toInt()
    val borde = 3 * densidad
    val radio = px / 2f
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    pincel.color = android.graphics.Color.WHITE
    canvas.drawCircle(radio, radio, radio, pincel)
    pincel.color = color.toArgb()
    canvas.drawCircle(radio, radio, radio - borde, pincel)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

private suspend fun encuadrar(camara: CameraPositionState, estado: MapaUiState, context: Context) {
    val yo = estado.miUbicacion
    if (yo != null) {
        camara.animate(CameraUpdateFactory.newLatLngZoom(LatLng(yo.lat, yo.lng), 17f), ANIMACION_MS)
        return
    }
    val mapa = estado.mapa ?: return
    val puntos = mapa.personal.map { LatLng(it.lat, it.lng) } +
        mapa.incidentes.map { LatLng(it.lat, it.lng) } +
        mapa.zonas.map { LatLng(it.lat, it.lng) }

    when {
        puntos.size == 1 -> camara.animate(CameraUpdateFactory.newLatLngZoom(puntos.first(), 17f), ANIMACION_MS)
        puntos.size > 1 -> {
            val caja = LatLngBounds.builder().apply { puntos.forEach { include(it) } }.build()
            val margenPx = (48 * context.resources.displayMetrics.density).toInt()
            camara.animate(CameraUpdateFactory.newLatLngBounds(caja, margenPx), ANIMACION_MS)
        }
        mapa.obra.lat != null && mapa.obra.lng != null ->
            camara.animate(CameraUpdateFactory.newLatLngZoom(LatLng(mapa.obra.lat, mapa.obra.lng), 16f), ANIMACION_MS)
    }
}

@Composable
private fun BotonMapa(icono: androidx.compose.ui.graphics.vector.ImageVector, descripcion: String, onClick: () -> Unit) {
    SmallFloatingActionButton(onClick = onClick, containerColor = Superficie, contentColor = BluePrimary) {
        Icon(icono, contentDescription = descripcion)
    }
}

@Composable
private fun Leyenda(
    mapa: MapaDto?,
    capas: Set<CapaMapa>,
    puedeEditarZonas: Boolean,
    onAlternar: (CapaMapa) -> Unit,
    onCerrar: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Puntos de interés"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark, modifier = Modifier.weight(1f))
                IconButton(onClick = onCerrar, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = t("Ocultar"), tint = TextMuted)
                }
            }
            FilaLeyenda("Personal en campo", COLOR_PERSONAL, mapa?.personal?.size, CapaMapa.PERSONAL in capas) { onAlternar(CapaMapa.PERSONAL) }
            FilaLeyenda("Incidentes", COLOR_INCIDENTE, mapa?.incidentes?.size, CapaMapa.INCIDENTES in capas) { onAlternar(CapaMapa.INCIDENTES) }
            FilaLeyenda("Zonas de riesgo", COLOR_RIESGO, mapa?.zonas?.count { it.tipo == "RIESGO" }, CapaMapa.ZONAS_RIESGO in capas) { onAlternar(CapaMapa.ZONAS_RIESGO) }
            FilaLeyenda("Áreas seguras", COLOR_SEGURA, mapa?.zonas?.count { it.tipo == "SEGURA" }, CapaMapa.AREAS_SEGURAS in capas) { onAlternar(CapaMapa.AREAS_SEGURAS) }
            if (puedeEditarZonas) {
                Text(
                    t("Mantén presionado el mapa para crear una zona"),
                    fontSize = 11.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FilaLeyenda(texto: String, color: Color, cantidad: Int?, visible: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (visible) color else BorderGray)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(t(texto), fontSize = 13.sp, color = if (visible) TextDark else TextMuted, modifier = Modifier.weight(1f))
        if (cantidad != null) Text("$cantidad", fontSize = 13.sp, color = TextMuted)
        Checkbox(checked = visible, onCheckedChange = { onClick() }, modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun NuevaZonaDialog(
    guardando: Boolean,
    onGuardar: (nombre: String, tipo: String, radio: Double, descripcion: String?) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("RIESGO") }
    var radioTexto by remember { mutableStateOf("30") }
    var descripcion by remember { mutableStateOf("") }
    val radio = radioTexto.replace(',', '.').toDoubleOrNull()
    val radioValido = radio != null && radio in 5.0..2000.0
    val valido = nombre.isNotBlank() && radioValido

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text(t("Nueva zona")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tipo == "RIESGO",
                        onClick = { tipo = "RIESGO" },
                        label = { Text(t("Zona de riesgo")) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = COLOR_RIESGO, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = tipo == "SEGURA",
                        onClick = { tipo = "SEGURA" },
                        label = { Text(t("Área segura")) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = COLOR_SEGURA, selectedLabelColor = Color.White)
                    )
                }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { if (it.length <= 120) nombre = it },
                    label = { Text(t("Nombre")) },
                    placeholder = { Text(t(if (tipo == "RIESGO") "Ej. Excavación profunda" else t("Ej. Punto de reunión"))) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = radioTexto,
                    onValueChange = { radioTexto = it },
                    label = { Text(t("Radio (metros)")) },
                    isError = radioTexto.isNotEmpty() && !radioValido,
                    supportingText = { Text(t("Entre 5 y 2000 m")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { if (it.length <= 500) descripcion = it },
                    label = { Text(t("Descripción (opcional)")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onGuardar(nombre, tipo, radio!!, descripcion) },
                enabled = valido && !guardando
            ) { Text(t(if (guardando) t("Guardando...") else t("Guardar"))) }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !guardando) { Text(t("Cancelar")) }
        }
    )
}

@Composable
private fun ZonaDialog(
    zona: ZonaMapaDto,
    puedeEliminar: Boolean,
    eliminando: Boolean,
    onEliminar: () -> Unit,
    onCerrar: () -> Unit
) {
    val riesgo = zona.tipo == "RIESGO"
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(t(zona.nombre)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    t(if (riesgo) t("Zona de riesgo") else t("Área segura")),
                    color = if (riesgo) COLOR_RIESGO else COLOR_SEGURA,
                    fontWeight = FontWeight.SemiBold
                )
                Text(t("Radio: ${zona.radio.toInt()} m"), fontSize = 13.sp, color = TextMuted)
                zona.descripcion?.let { Text(t(it), fontSize = 14.sp, color = TextDark) }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text(t("Cerrar")) }
        },
        dismissButton = {
            if (puedeEliminar) {
                TextButton(onClick = onEliminar, enabled = !eliminando) {
                    Text(t(if (eliminando) t("Eliminando...") else t("Eliminar")), color = COLOR_INCIDENTE)
                }
            }
        }
    )
}
