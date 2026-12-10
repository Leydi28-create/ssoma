package com.ssoma.app.core.ui.components

import com.ssoma.app.core.i18n.t

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ssoma.app.core.ui.theme.BluePrimary
import com.ssoma.app.core.ui.theme.BlueSoftBackground
import com.ssoma.app.core.ui.theme.TextDark
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.data.model.TrabajadorDto

// Tarjeta para identificar al trabajador: escaneando su QR o escribiendo el código.
// Una vez elegido muestra su nombre y área con la opción "Cambiar".
@Composable
fun TrabajadorSelector(
    trabajador: TrabajadorDto?,
    buscando: Boolean,
    onCodigo: (String) -> Unit,
    onQuitar: () -> Unit,
    onError: (String) -> Unit,
    // Cómo se nombra a la persona en esta pantalla: "trabajador", "vigía", etc.
    rol: String = "trabajador"
) {
    val context = LocalContext.current
    var mostrarEscaner by remember { mutableStateOf(false) }
    var mostrarCodigoManual by remember { mutableStateOf(false) }

    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) mostrarEscaner = true
        else onError(t("Se necesita el permiso de cámara para escanear el QR. También puedes ingresar el código manualmente."))
    }

    TarjetaBlanca {
        if (trabajador != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(BluePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(t(rol.replaceFirstChar { it.uppercase() }), fontSize = 12.sp, color = TextMuted)
                    Text(t(trabajador.nombre), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(t("Área: ${trabajador.area ?: "-"}"), fontSize = 12.sp, color = TextMuted)
                }
                TextButton(onClick = onQuitar) {
                    Text(t("Cambiar"), fontSize = 12.sp, color = BluePrimary)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BlueSoftBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(t("Escanear QR del $rol"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(t("Identifica al $rol con su fotocheck"), fontSize = 12.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (concedido) mostrarEscaner = true else permisoCamara.launch(Manifest.permission.CAMERA)
                        },
                        enabled = !buscando,
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                    ) {
                        if (buscando) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(t("Escanear"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            TextButton(onClick = { mostrarCodigoManual = true }, modifier = Modifier.align(Alignment.End)) {
                Text(t("Ingresar código manualmente"), fontSize = 12.sp, color = BluePrimary)
            }
        }
    }

    if (mostrarEscaner) {
        QrScannerDialog(
            onCodigo = { codigo ->
                mostrarEscaner = false
                onCodigo(codigo)
            },
            onCerrar = { mostrarEscaner = false }
        )
    }

    if (mostrarCodigoManual) {
        var codigo by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { mostrarCodigoManual = false },
            title = { Text(t("Código del $rol")) },
            text = {
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it.uppercase() },
                    placeholder = { Text("Ej. TRB-0001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarCodigoManual = false
                        onCodigo(codigo)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
                ) { Text(t("Buscar")) }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCodigoManual = false }) { Text(t("Cancelar")) }
            }
        )
    }
}
