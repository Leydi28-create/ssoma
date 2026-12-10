package com.ssoma.app.presentation.zanjas

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.location.LocationHelper
import com.ssoma.app.core.media.rememberCapturaFoto
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.SeccionTitulo
import com.ssoma.app.core.ui.components.TarjetaBlanca
import com.ssoma.app.core.ui.components.SignaturePad
import com.ssoma.app.core.ui.components.rememberFirmaState
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import kotlinx.coroutines.launch
import java.util.Locale

private val OPCIONES_PROFUNDIDAD = listOf("0.5", "1.0", "1.5", "2.0", "2.5", "3.0", "3.5", "4.0", "5.0", "6.0")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZanjaScreen(
    viewModel: ZanjaViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firmaState = rememberFirmaState()

    fun leerUbicacion() {
        viewModel.buscandoUbicacion()
        scope.launch {
            val ubicacion = runCatching { LocationHelper.obtenerUbicacion(context) }.getOrNull()
            viewModel.setUbicacion(ubicacion?.latitude, ubicacion?.longitude, LocationHelper.gpsActivado(context))
        }
    }

    val permisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.any { it }) leerUbicacion() else viewModel.ubicacionDenegada()
    }

    val tomarFoto = rememberCapturaFoto(onFoto = viewModel::setFoto)

    // Al entrar se toma la ubicación automáticamente
    LaunchedEffect(Unit) {
        if (LocationHelper.tienePermiso(context)) leerUbicacion()
        else permisoUbicacion.launch(LocationHelper.PERMISOS)
    }

    LaunchedEffect(uiState.guardado) {
        if (uiState.guardado) {
            val mensaje = if (uiState.guardadoOffline) t("Sin conexión: guardado en el celular. Se enviará solo al volver la conexión.") else t("Inspección de zanja registrada")
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Inspección de Zanjas"), fontWeight = FontWeight.Bold) },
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
            // Foto de la zanja con botón de cámara
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                val foto = uiState.foto
                if (foto != null) {
                    Image(
                        bitmap = foto.asImageBitmap(),
                        contentDescription = t("Foto de la zanja"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF8D6E63), Color(0xFF5D4037)))),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Terrain, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                        Text(t("Toma una foto de la zanja"), color = Color.White, fontSize = 13.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BluePrimary)
                        .clickable { tomarFoto() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = t("Tomar foto"), tint = Color.White)
                }
            }

            SeccionTitulo(t("Datos de la inspección"))

            TarjetaBlanca {
                if (uiState.obras.size > 1) {
                    SelectorObra(uiState, onSeleccionar = viewModel::seleccionarObra)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Etiqueta(t("Profundidad de la zanja (m)"))
                SelectorProfundidad(valor = uiState.profundidad, onCambio = viewModel::cambiarProfundidad)

                Spacer(modifier = Modifier.height(12.dp))

                Etiqueta(t("Ubicación (GPS)"))
                OutlinedTextField(
                    value = when {
                        uiState.lat != null && uiState.lng != null ->
                            String.format(Locale.US, "%.4f, %.4f", uiState.lat, uiState.lng)
                        uiState.obteniendoUbicacion -> t("Obteniendo ubicación...")
                        else -> t("Sin ubicación")
                    },
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        if (uiState.obteniendoUbicacion) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = BluePrimary)
                        } else {
                            IconButton(onClick = {
                                if (LocationHelper.tienePermiso(context)) leerUbicacion()
                                else permisoUbicacion.launch(LocationHelper.PERMISOS)
                            }) {
                                Icon(Icons.Default.LocationOn, contentDescription = t("Actualizar ubicación"), tint = BluePrimary)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            SeccionTitulo(t("Checklist de seguridad"))

            TarjetaBlanca {
                uiState.checklist.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.alternarItem(index) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.cumple) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (item.cumple) t("Cumple") else t("No cumple"),
                            tint = if (item.cumple) AccentGreen else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(t(item.item), fontSize = 14.sp, color = TextDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TarjetaBlanca {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(t("Firma del supervisor"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    TextButton(onClick = { firmaState.limpiar() }) {
                        Text(t("Limpiar"), fontSize = 12.sp, color = BluePrimary)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Superficie)
                        .border(1.dp, BorderGray, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (firmaState.estaVacia) {
                        Text(t("Firme aquí"), color = TextMuted.copy(alpha = 0.6f), fontSize = 13.sp)
                    }
                    SignaturePad(state = firmaState, modifier = Modifier.fillMaxSize())
                }
            }

            uiState.error?.let { mensaje ->
                Spacer(modifier = Modifier.height(16.dp))
                BannerError(mensaje, onClick = viewModel::limpiarError)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { viewModel.guardar(firmaState.aBitmap()) },
                enabled = !uiState.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorProfundidad(valor: String, onCambio: (String) -> Unit) {
    var expandido by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            placeholder = { Text("Ej. 3.5") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            OPCIONES_PROFUNDIDAD.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text("$opcion m") },
                    onClick = {
                        onCambio(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorObra(uiState: ZanjaUiState, onSeleccionar: (Int) -> Unit) {
    var expandido by remember { mutableStateOf(false) }
    val seleccionada = uiState.obras.firstOrNull { it.id == uiState.obraId }

    Etiqueta(t("Obra"))
    ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
        OutlinedTextField(
            value = seleccionada?.nombre ?: "",
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            uiState.obras.forEach { obra ->
                DropdownMenuItem(
                    text = { Text(t(obra.nombre)) },
                    onClick = {
                        onSeleccionar(obra.id)
                        expandido = false
                    }
                )
            }
        }
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(t(texto), fontSize = 12.sp, color = TextMuted, modifier = Modifier.padding(bottom = 4.dp))
}
