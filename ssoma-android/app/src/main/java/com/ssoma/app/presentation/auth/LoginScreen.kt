package com.ssoma.app.presentation.auth

import com.ssoma.app.core.ui.theme.SuperficieCampo
import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.R
import com.ssoma.app.core.ui.components.BannerError
import com.ssoma.app.core.ui.components.BotonDegradado
import com.ssoma.app.core.ui.components.CirculosDecorativos
import com.ssoma.app.core.ui.components.sombraSuave
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.AzulProfundo
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.SurfaceGray
import com.ssoma.app.core.ui.theme.TextMuted

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onLogin: (String, String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToRegister: () -> Unit,
    serverUrl: String,
    onResetState: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val isLoading = uiState is AuthUiState.Loading

    // Limpiar estado al salir
    DisposableEffect(Unit) {
        onDispose { onResetState() }
    }

    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AzulMarca,
        unfocusedBorderColor = BorderGray,
        focusedLeadingIconColor = AzulMarca,
        unfocusedLeadingIconColor = AzulMarca.copy(alpha = 0.7f),
        focusedLabelColor = AzulMarca,
        focusedContainerColor = SuperficieCampo,
        unfocusedContainerColor = SuperficieCampo
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceGray)
            .verticalScroll(rememberScrollState())
    ) {
        // Encabezado azul con degradado + tarjeta que lo pisa
        Box(modifier = Modifier.fillMaxWidth()) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(Brush.verticalGradient(listOf(AzulMarca, Color(0xFF0D3FA6), AzulProfundo)))
                ) {
                    CirculosDecorativos(modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(start = 8.dp, end = 24.dp, top = 8.dp, bottom = 72.dp)) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("Atrás"), tint = Color.White)
                        }
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f))
                                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_casco),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(t("Bienvenido"), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    t("Ingresa para continuar con tus inspecciones"),
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        // Tarjeta del formulario (sube sobre el encabezado)
        val forma = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .padding(horizontal = 18.dp)
                .offset(y = (-88).dp)
                .fillMaxWidth()
                .sombraSuave(elevacion = 20.dp, forma = forma)
                .clip(forma)
                .background(Superficie)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text(t("Iniciar sesión"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BlueDark)
            Text(
                text = t("Usa el correo y la contraseña de tu cuenta."),
                fontSize = 13.5.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            if (uiState is AuthUiState.Error) {
                BannerError(uiState.message)
                Spacer(modifier = Modifier.height(16.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(t("Correo electrónico")) },
                placeholder = { Text(t("ejemplo@ssoma.com")) },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = coloresCampo
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(t("Contraseña")) },
                placeholder = { Text("••••••••") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (passwordVisible) t("Ocultar contraseña") else t("Mostrar contraseña"),
                            tint = TextMuted
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    onLogin(email, password)
                }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = coloresCampo
            )

            Spacer(modifier = Modifier.height(24.dp))

            BotonDegradado(
                texto = t("Iniciar sesión"),
                onClick = {
                    focusManager.clearFocus()
                    onLogin(email, password)
                },
                enabled = !isLoading,
                cargando = isLoading
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Botón de prueba rápida con credenciales del seed
            OutlinedButton(
                onClick = {
                    email = "admin@ssoma.com"
                    password = "Admin123*"
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderGray)
            ) {
                Text(text = t("Usar cuenta Admin de prueba"), fontSize = 13.sp, color = AzulMarca, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-72).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = t("¿No tienes una cuenta?"), fontSize = 14.sp, color = TextMuted)
                TextButton(onClick = onNavigateToRegister) {
                    Text(text = t("Crear cuenta"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AzulMarca)
                }
            }
            Text(text = t("Servidor: $serverUrl"), fontSize = 11.sp, color = TextMuted.copy(alpha = 0.7f))
        }
    }
}
