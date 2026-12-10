package com.ssoma.app.presentation.auth

import com.ssoma.app.core.i18n.t

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.R
import com.ssoma.app.core.ui.components.BotonDegradado
import com.ssoma.app.core.ui.theme.ArchivoExpandida
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.AzulProfundo

// Sombra suave para que el texto blanco se lea sobre la foto
private val sombra = Shadow(color = Color.Black.copy(alpha = 0.40f), offset = Offset(0f, 2f), blurRadius = 10f)

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    serverUrl: String,
    onUpdateServerUrl: (String) -> Unit
) {
    var showServerDialog by remember { mutableStateOf(false) }
    var tempUrl by remember(serverUrl) { mutableStateOf(serverUrl) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Foto de fondo: trabajadora con EPP en obra (Pexels, licencia libre)
        Image(
            painter = painterResource(R.drawable.fondo_bienvenida),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Capa azul de marca: intensa arriba y abajo, abierta al centro
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xF21259D6),
                        0.30f to Color(0xA60D3FA6),
                        0.52f to Color(0x400A2A66),
                        0.70f to Color(0xD90A2A66),
                        1.0f to Color(0xFF071D4A)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ajustes del servidor (esquina superior derecha)
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { showServerDialog = true },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = t("Configurar servidor"), tint = Color.White.copy(alpha = 0.75f))
                }
            }

            // Sello de vidrio con el casco
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_casco),
                    contentDescription = t("Logo SSOMA"),
                    tint = Color.White,
                    modifier = Modifier.size(62.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SSOMA",
                fontSize = 52.sp,
                lineHeight = 56.sp,
                fontFamily = ArchivoExpandida,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 3.sp,
                style = LocalTextStyle.current.copy(shadow = sombra)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = t("Seguridad, Salud Ocupacional\ny Medio Ambiente"),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Center,
                lineHeight = 23.sp,
                style = LocalTextStyle.current.copy(shadow = sombra)
            )

            // Espacio para que se vea la foto
            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = t("Trabajando seguros,\nconstruimos un mejor futuro"),
                fontSize = 22.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = sombra)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Lo que hace la app, en tres chips de vidrio del mismo ancho.
            // Ícono arriba y texto abajo: caben con letra grande y en cualquier idioma.
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipVidrio(Icons.Rounded.TaskAlt, t("Inspecciones"), Modifier.weight(1f).fillMaxHeight())
                ChipVidrio(Icons.Rounded.Shield, t("Incidentes"), Modifier.weight(1f).fillMaxHeight())
                ChipVidrio(Icons.Rounded.Map, t("Mapa"), Modifier.weight(1f).fillMaxHeight())
            }

            Spacer(modifier = Modifier.height(26.dp))

            BotonDegradado(texto = t("Iniciar sesión"), onClick = onNavigateToLogin, alto = 56.dp)

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onNavigateToRegister,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AzulProfundo)
            ) {
                Text(text = t("Crear cuenta"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "v1.0.0", fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
        }
    }

    // Modal para ajustar URL del backend en caso de emulador o celular físico
    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = Color.White,
            title = { Text(t("Configurar servidor"), fontWeight = FontWeight.Bold, color = AzulProfundo) },
            text = {
                Column {
                    Text(
                        text = t("• Producción (Railway): https://ssoma-api-production.up.railway.app/api/\n• Emulador con backend local: http://10.0.2.2:3000/api/"),
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempUrl,
                        onValueChange = { tempUrl = it },
                        label = { Text("API URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateServerUrl(tempUrl)
                        showServerDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulMarca)
                ) {
                    Text(t("Guardar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text(t("Cancelar"), color = AzulMarca)
                }
            }
        )
    }
}

@Composable
private fun ChipVidrio(icono: ImageVector, texto: String, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(forma)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), forma)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            t(texto),
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
