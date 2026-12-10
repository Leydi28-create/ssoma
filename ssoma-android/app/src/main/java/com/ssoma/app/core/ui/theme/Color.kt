package com.ssoma.app.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// =====================================================================
// SSOMA · Paleta azul premium (modo claro y modo oscuro)
// Los azules de marca, degradados y colores de estado son iguales en
// ambos modos. Los neutros (fondos, tarjetas, textos, bordes) cambian
// según el tema: se leen con LocalModoOscuro dentro de la interfaz.
// =====================================================================

/** true cuando la app está en modo oscuro (lo provee SSOMATheme). */
val LocalModoOscuro = staticCompositionLocalOf { false }

// Azules de marca (fijos)
val AzulProfundo = Color(0xFF0A2A66)
val AzulNoche = Color(0xFF071D4A)
val AzulMarca = Color(0xFF1259D6)
val AzulBrillante = Color(0xFF2F7BFF)
val AzulCielo = Color(0xFF5BB4FF)

// Degradados de marca (fijos)
val DegradadoMarca = Brush.linearGradient(listOf(AzulBrillante, AzulMarca, AzulProfundo))
val DegradadoBoton = Brush.horizontalGradient(listOf(AzulBrillante, AzulMarca))
val DegradadoBarra = Brush.horizontalGradient(listOf(AzulMarca, Color(0xFF0D3FA6), AzulProfundo))

/** Valores crudos de cada modo (los usa el tema de Material). */
object PaletaClara {
    val fondo = Color(0xFFF3F6FB)
    val superficie = Color(0xFFFFFFFF)
    val superficieCampo = Color(0xFFF8FAFF)
    val tinta = Color(0xFF0F1B33)
    val titulo = AzulProfundo
    val atenuado = Color(0xFF64748B)
    val borde = Color(0xFFE2E8F0)
    val azulSuave = Color(0xFFE8F0FF)
}

object PaletaOscura {
    val fondo = Color(0xFF0B1220)
    val superficie = Color(0xFF151F33)
    val superficieCampo = Color(0xFF1B2740)
    val tinta = Color(0xFFE6EDF8)
    val titulo = Color(0xFFCFE0FF)
    val atenuado = Color(0xFF94A3B8)
    val borde = Color(0xFF26324A)
    val azulSuave = Color(0xFF1A2C52)
}

@Composable @ReadOnlyComposable
private fun oscuro() = LocalModoOscuro.current

// ---------------------------------------------------------------------
// Neutros que cambian con el tema (usar solo dentro de @Composable)
// ---------------------------------------------------------------------
val FondoAzulado: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.fondo else PaletaClara.fondo
val Superficie: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.superficie else PaletaClara.superficie
val SuperficieCampo: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.superficieCampo else PaletaClara.superficieCampo
val Tinta: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.tinta else PaletaClara.tinta
val AzulSuave: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.azulSuave else PaletaClara.azulSuave

// Nombres que usan las pantallas
val BluePrimary = AzulMarca           // barras superiores y botones (fijo)
val BlueLight = AzulBrillante
val BlueDark: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.titulo else PaletaClara.titulo // títulos
val BlueSoftBackground: Color @Composable @ReadOnlyComposable get() = AzulSuave // botones de cámara, resaltados

val AccentRed = Color(0xFFE5383B)
val AccentGreen = Color(0xFF16A34A)
val AccentOrange = Color(0xFFF06A0F)
val AccentAmber = Color(0xFFF5B300)
val AccentTeal = Color(0xFF0E8FB8)
val AccentPurple = Color(0xFF5B4BDB)

val SurfaceGray: Color @Composable @ReadOnlyComposable get() = FondoAzulado
val TextDark: Color @Composable @ReadOnlyComposable get() = Tinta
val TextMuted: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.atenuado else PaletaClara.atenuado
val BorderGray: Color @Composable @ReadOnlyComposable get() = if (oscuro()) PaletaOscura.borde else PaletaClara.borde

val White = Color(0xFFFFFFFF)
val Black = Color(0xFF000000)

// Compatibilidad con nombres usados en algunos archivos
val Asfalto: Color @Composable @ReadOnlyComposable get() = Tinta
val AmarilloTinta = Color(0xFF7A5300)
