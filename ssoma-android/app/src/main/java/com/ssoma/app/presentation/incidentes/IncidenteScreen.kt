package com.ssoma.app.presentation.incidentes

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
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
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BlueSoftBackground
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.ui.theme.AmarilloTinta
import com.ssoma.app.core.ui.theme.Asfalto
import com.ssoma.app.core.util.Fechas
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private val AMARILLO = Color(0xFFF5B300)

// Valor que espera la API -> texto y color del botón
private val GRAVEDADES = listOf(
    Triple("LEVE", "Leve", AccentGreen),
    Triple("MODERADO", "Moderado", AMARILLO),
    Triple("SEVERO", "Severo", AccentRed)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidenteScreen(
    viewModel: IncidenteViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tomarFoto = rememberCapturaFoto(onFoto = viewModel::agregarFoto)

    fun leerUbicacion() {
        viewModel.buscandoUbicacion()
        scope.launch {
            val ubicacion = runCatching { LocationHelper.obtenerUbicacion(context) }.getOrNull()
            viewModel.setUbicacion(ubicacion?.latitude, ubicacion?.longitude)
        }
    }

    // Primero la fecha y luego la hora, con los selectores nativos de Android
    fun elegirFechaHora() {
        val cal = Calendar.getInstance().apply { timeInMillis = uiState.fecha }
        DatePickerDialog(context, { _, anio, mes, dia ->
            TimePickerDialog(context, { _, hora, minuto ->
                cal.set(anio, mes, dia, hora, minuto, 0)
                viewModel.cambiarFecha(cal.timeInMillis)
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    LaunchedEffect(Unit) {
        if (LocationHelper.tienePermiso(context)) leerUbicacion()
    }

    LaunchedEffect(uiState.enviado) {
        if (uiState.enviado) {
            val mensaje = if (uiState.guardadoOffline) t("Sin conexión: guardado en el celular. Se enviará solo al volver la conexión.") else t("Reporte de incidente enviado")
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Reporte de Incidentes"), fontWeight = FontWeight.Bold) },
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
        containerColor = Superficie
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Accidente / Casi accidente
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("ACCIDENTE" to "Accidente", "CASI_ACCIDENTE" to "Casi accidente").forEach { (valor, texto) ->
                    val seleccionado = uiState.tipo == valor
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (seleccionado) AccentRed else Color(0xFFEFF3FA))
                            .clickable { viewModel.seleccionarTipo(valor) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            t(texto),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (seleccionado) Color.White else TextDark
                        )
                    }
                }
            }

            Etiqueta(t("Fecha y hora"))
            CampoSoloLectura(
                valor = Fechas.fechaHora(uiState.fecha),
                icono = { Icon(Icons.Default.CalendarMonth, contentDescription = t("Elegir fecha"), tint = TextMuted) },
                onClick = ::elegirFechaHora
            )

            Etiqueta(t("Ubicación (GPS)"))
            CampoSoloLectura(
                valor = when {
                    uiState.lat != null && uiState.lng != null ->
                        String.format(Locale.US, "%.4f, %.4f", uiState.lat, uiState.lng)
                    uiState.obteniendoUbicacion -> t("Obteniendo ubicación...")
                    else -> t("Toca para obtener la ubicación")
                },
                icono = {
                    if (uiState.obteniendoUbicacion) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = BluePrimary)
                    } else {
                        Icon(Icons.Default.LocationOn, contentDescription = t("Actualizar ubicación"), tint = TextMuted)
                    }
                },
                onClick = { if (!uiState.obteniendoUbicacion) leerUbicacion() }
            )

            Etiqueta(t("Tipo de incidente"))
            SelectorCategoria(
                categorias = uiState.categorias,
                seleccionada = uiState.categoria,
                onSeleccionar = viewModel::seleccionarCategoria
            )

            Etiqueta(t("Gravedad"))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GRAVEDADES.forEach { (valor, texto, color) ->
                    val seleccionado = uiState.gravedad == valor
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (seleccionado) color else color.copy(alpha = 0.15f))
                            .clickable { viewModel.seleccionarGravedad(valor) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            t(texto),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            // Sobre amarillo el texto blanco no se lee: usar tinta oscura
                            color = when {
                                color == AMARILLO && seleccionado -> Asfalto
                                color == AMARILLO -> AmarilloTinta
                                seleccionado -> Color.White
                                else -> color
                            }
                        )
                    }
                }
            }

            Etiqueta(t("Descripción"))
            OutlinedTextField(
                value = uiState.descripcion,
                onValueChange = viewModel::cambiarDescripcion,
                placeholder = { Text(t("Ej. Trabajador resbaló en la zona de acceso a la obra")) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Etiqueta(t("Fotos del incidente (${uiState.fotos.size}/$MAX_FOTOS_INCIDENTE)"))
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
                if (uiState.fotos.size < MAX_FOTOS_INCIDENTE) {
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
                onClick = viewModel::enviar,
                enabled = !uiState.enviando,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
            ) {
                if (uiState.enviando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(t("Enviar reporte"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(
        t(texto),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextDark,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
    )
}

// Campo que no se escribe: al tocarlo abre un selector
@Composable
private fun CampoSoloLectura(valor: String, icono: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, BorderGray, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(t(valor), fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
        icono()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorCategoria(categorias: List<String>, seleccionada: String?, onSeleccionar: (String) -> Unit) {
    var expandido by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
        OutlinedTextField(
            value = seleccionada ?: "",
            onValueChange = {},
            readOnly = true,
            placeholder = { Text(t(if (categorias.isEmpty()) t("Cargando...") else t("Selecciona el tipo"))) },
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            categorias.forEach { categoria ->
                DropdownMenuItem(
                    text = { Text(t(categoria)) },
                    onClick = {
                        onSeleccionar(categoria)
                        expandido = false
                    }
                )
            }
        }
    }
}
