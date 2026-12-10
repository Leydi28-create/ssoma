package com.ssoma.app.presentation.confinados

import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import com.ssoma.app.core.ui.theme.DegradadoBarra
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.location.LocationHelper
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.SeccionTitulo
import com.ssoma.app.core.ui.components.TarjetaBlanca
import com.ssoma.app.core.ui.components.TrabajadorSelector
import com.ssoma.app.core.ui.theme.AccentGreen
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.util.Fechas
import com.ssoma.app.data.model.InspeccionDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspacioConfinadoScreen(
    viewModel: EspacioConfinadoViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var confirmarSalida by remember { mutableStateOf<InspeccionDto?>(null) }

    // Reloj para los cronómetros; el tiempo se calcula desde la hora de ingreso guardada en el servidor
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = System.currentTimeMillis()
            delay(1000)
        }
    }

    // GPS opcional: si hay permiso se adjunta la ubicación, si no se registra igual
    LaunchedEffect(Unit) {
        if (LocationHelper.tienePermiso(context)) {
            scope.launch {
                val ubicacion = runCatching { LocationHelper.obtenerUbicacion(context) }.getOrNull()
                viewModel.setUbicacion(ubicacion?.latitude, ubicacion?.longitude)
            }
        }
    }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.background(DegradadoBarra),
                title = { Text(t("Espacios Confinados"), fontWeight = FontWeight.Bold) },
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

            SeccionTitulo(t("Mediciones de gases"))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TarjetaGas("H₂S", "ppm", "0", Gas.H2S, uiState.gases[Gas.H2S].orEmpty(), viewModel::cambiarGas, Modifier.weight(1f))
                TarjetaGas("O₂", "%", "20.9", Gas.O2, uiState.gases[Gas.O2].orEmpty(), viewModel::cambiarGas, Modifier.weight(1f))
                TarjetaGas("Explosividad", "% LEL", "0", Gas.LEL, uiState.gases[Gas.LEL].orEmpty(), viewModel::cambiarGas, Modifier.weight(1f))
            }
            Text(
                t("Rangos seguros: O₂ 19.5–23.5 % · H₂S < 10 ppm · LEL < 10 %"),
                fontSize = 11.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.lugar,
                onValueChange = viewModel::cambiarLugar,
                label = { Text(t("Lugar del espacio confinado")) },
                placeholder = { Text(t("Ej. Planta de tratamiento")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
            )

            uiState.error?.let { mensaje ->
                Spacer(modifier = Modifier.height(12.dp))
                BannerError(mensaje)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = viewModel::registrarIngreso,
                enabled = !uiState.registrando,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
            ) {
                if (uiState.registrando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(t("Registrar ingreso"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Personal dentro del espacio confinado
            uiState.activos.forEach { ingreso ->
                IngresoActivo(
                    ingreso = ingreso,
                    ahora = ahora,
                    finalizando = uiState.finalizandoId == ingreso.id,
                    onFinalizar = { confirmarSalida = ingreso }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    confirmarSalida?.let { ingreso ->
        AlertDialog(
            onDismissRequest = { confirmarSalida = null },
            title = { Text(t("Finalizar salida")) },
            text = { Text(t("¿Confirmas que ${ingreso.trabajador?.nombre ?: "el trabajador"} salió del espacio confinado?")) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarSalida = null
                        viewModel.finalizarSalida(ingreso.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) { Text(t("Sí, finalizar")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = null }) { Text(t("Cancelar")) }
            }
        )
    }
}

@Composable
private fun TarjetaGas(
    etiqueta: String,
    unidad: String,
    placeholder: String,
    gas: Gas,
    valor: String,
    onCambio: (Gas, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val numero = valor.aNumero()
    val color = when {
        numero == null -> TextMuted
        LimitesGas.esSeguro(gas, numero) -> AccentGreen
        else -> AccentRed
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(t(etiqueta), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                BasicTextField(
                    value = valor,
                    onValueChange = { onCambio(gas, it) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Start),
                    modifier = Modifier.weight(1f),
                    decorationBox = { campo ->
                        if (valor.isEmpty()) Text(t(placeholder), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextMuted.copy(alpha = 0.4f))
                        campo()
                    }
                )
            }
            Text(t(unidad), fontSize = 11.sp, color = color)
        }
    }
}

@Composable
private fun IngresoActivo(
    ingreso: InspeccionDto,
    ahora: Long,
    finalizando: Boolean,
    onFinalizar: () -> Unit
) {
    val horaIngreso = Fechas.parseIso(ingreso.medicionGas?.horaIngreso)
    val lugar = ingreso.datos?.get("lugar") as? String

    SeccionTitulo(t("Tiempo de permanencia"))

    TarjetaBlanca {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceGray, RoundedCornerShape(10.dp))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = t(horaIngreso?.let { Fechas.duracion(ahora - it) } ?: "--:--:--"),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = BlueDark
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onFinalizar,
            enabled = !finalizando,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
        ) {
            if (finalizando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text(t("Finalizar salida"), fontWeight = FontWeight.Bold)
            }
        }
    }

    SeccionTitulo(t("Registro de ingreso"))

    TarjetaBlanca {
        FilaDato("Trabajador:", ingreso.trabajador?.nombre ?: "-")
        FilaDato("Hora de ingreso:", horaIngreso?.let { Fechas.hora(it) } ?: "-")
        FilaDato("Ubicación:", lugar ?: "-")
        ingreso.medicionGas?.let { gas ->
            FilaDato("Gases:", "H₂S ${gas.h2s} ppm · O₂ ${gas.o2} % · LEL ${gas.lel} %")
        }
    }
}

@Composable
private fun FilaDato(etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(t(etiqueta), fontSize = 13.sp, color = TextMuted, modifier = Modifier.width(120.dp))
        Text(t(valor), fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
    }
}
