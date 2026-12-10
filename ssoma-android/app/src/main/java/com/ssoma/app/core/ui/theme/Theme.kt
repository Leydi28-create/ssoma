package com.ssoma.app.core.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val EsquemaClaro = lightColorScheme(
    primary = AzulMarca,
    onPrimary = White,
    primaryContainer = PaletaClara.azulSuave,
    onPrimaryContainer = AzulProfundo,
    secondary = AzulProfundo,
    onSecondary = White,
    // Pastilla del ítem activo en la barra inferior
    secondaryContainer = PaletaClara.azulSuave,
    onSecondaryContainer = AzulMarca,
    tertiary = AccentTeal,
    onTertiary = White,
    background = PaletaClara.fondo,
    onBackground = PaletaClara.tinta,
    surface = PaletaClara.superficie,
    onSurface = PaletaClara.tinta,
    surfaceVariant = PaletaClara.azulSuave,
    onSurfaceVariant = PaletaClara.atenuado,
    outline = Color(0xFFCBD5E1),
    outlineVariant = PaletaClara.borde,
    error = AccentRed,
    onError = White
)

private val EsquemaOscuro = darkColorScheme(
    primary = AzulBrillante,
    onPrimary = White,
    primaryContainer = PaletaOscura.azulSuave,
    onPrimaryContainer = PaletaOscura.titulo,
    secondary = AzulCielo,
    onSecondary = AzulNoche,
    secondaryContainer = PaletaOscura.azulSuave,
    onSecondaryContainer = AzulCielo,
    tertiary = AccentTeal,
    onTertiary = White,
    background = PaletaOscura.fondo,
    onBackground = PaletaOscura.tinta,
    surface = PaletaOscura.superficie,
    onSurface = PaletaOscura.tinta,
    surfaceVariant = PaletaOscura.superficieCampo,
    onSurfaceVariant = PaletaOscura.atenuado,
    surfaceContainer = PaletaOscura.superficie,
    surfaceContainerHigh = PaletaOscura.superficieCampo,
    surfaceContainerHighest = PaletaOscura.superficieCampo,
    outline = Color(0xFF3A4A66),
    outlineVariant = PaletaOscura.borde,
    error = Color(0xFFFF6B6E),
    onError = White
)

private val SsomaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SSOMATheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = (if (darkTheme) AzulNoche else AzulMarca).toArgb()
            window.navigationBarColor = (if (darkTheme) PaletaOscura.superficie else White).toArgb()
            val controlador = WindowCompat.getInsetsController(window, view)
            controlador.isAppearanceLightStatusBars = false
            controlador.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalModoOscuro provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SsomaShapes,
            content = content
        )
    }
}
