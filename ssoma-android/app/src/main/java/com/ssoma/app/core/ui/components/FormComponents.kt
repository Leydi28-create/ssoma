package com.ssoma.app.core.ui.components

import com.ssoma.app.core.ui.theme.BlueDark
import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.i18n.t

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.ui.theme.AccentRed
import com.ssoma.app.core.ui.theme.AzulBrillante
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.AzulProfundo
import com.ssoma.app.core.ui.theme.DegradadoBoton

// Piezas comunes de la interfaz

/** Sombra suave teñida de azul: da profundidad sin verse sucia. */
fun Modifier.sombraSuave(
    elevacion: Dp = 10.dp,
    forma: Shape = RoundedCornerShape(16.dp),
    color: Color = AzulMarca
): Modifier = this.shadow(
    elevation = elevacion,
    shape = forma,
    ambientColor = color.copy(alpha = 0.10f),
    spotColor = color.copy(alpha = 0.22f)
)

/** Título de sección con una barra de color de marca. */
@Composable
fun SeccionTitulo(texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .background(
                    Brush.verticalGradient(listOf(AzulBrillante, AzulMarca)),
                    RoundedCornerShape(2.dp)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = t(texto),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = BlueDark
        )
    }
}

/** Panel blanco con sombra azulada suave. */
@Composable
fun TarjetaBlanca(content: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(16.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(elevacion = 8.dp, forma = forma),
        shape = forma,
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun BannerError(mensaje: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AccentRed.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(t(mensaje), color = Color(0xFFB42325), fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Botón principal con degradado azul y sombra de color. */
@Composable
fun BotonDegradado(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cargando: Boolean = false,
    alto: Dp = 54.dp
) {
    val forma = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .sombraSuave(elevacion = if (enabled) 12.dp else 0.dp, forma = forma)
            .clip(forma)
            .background(DegradadoBoton)
            .alpha(if (enabled) 1f else 0.6f)
            .clickable(enabled = enabled && !cargando, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (cargando) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(t(texto), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Placa de ícono premium: degradado de dos tonos, brillo superior
 * y sombra del mismo color. Se usa en el menú y listas.
 */
@Composable
fun PlacaIcono(
    icono: ImageVector,
    colorClaro: Color,
    colorOscuro: Color,
    modifier: Modifier = Modifier,
    tamano: Dp = 52.dp,
    tamanoIcono: Dp = 28.dp
) {
    val forma = RoundedCornerShape(tamano * 0.3f)
    Box(
        modifier = modifier
            .size(tamano)
            .sombraSuave(elevacion = 8.dp, forma = forma, color = colorOscuro)
            .clip(forma)
            .background(Brush.linearGradient(listOf(colorClaro, colorOscuro))),
        contentAlignment = Alignment.Center
    ) {
        // Brillo diagonal superior
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.1f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.2f, size.height * 0.1f)
            )
        }
        Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(tamanoIcono))
    }
}

/** Círculos translúcidos decorativos para encabezados con degradado. */
@Composable
fun CirculosDecorativos(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(
            color = Color.White.copy(alpha = 0.07f),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.95f, size.height * 0.05f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = size.width * 0.26f,
            center = Offset(size.width * 0.72f, size.height * 0.95f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.05f),
            radius = size.width * 0.16f,
            center = Offset(size.width * 0.05f, size.height * 0.55f)
        )
    }
}
