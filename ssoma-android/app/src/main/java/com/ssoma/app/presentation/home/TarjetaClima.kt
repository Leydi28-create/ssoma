package com.ssoma.app.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssoma.app.core.i18n.I18n
import com.ssoma.app.core.i18n.t
import com.ssoma.app.core.ui.components.PlacaIcono
import com.ssoma.app.core.ui.components.sombraSuave
import com.ssoma.app.core.ui.theme.AccentAmber
import com.ssoma.app.core.ui.theme.ArchivoExpandida
import com.ssoma.app.core.ui.theme.AzulMarca
import com.ssoma.app.core.ui.theme.Superficie
import com.ssoma.app.core.ui.theme.TextMuted
import com.ssoma.app.core.ui.theme.Tinta
import com.ssoma.app.data.clima.AlertaClima
import com.ssoma.app.data.clima.Cielo
import com.ssoma.app.data.clima.Clima
import com.ssoma.app.data.clima.EstadoClima
import com.ssoma.app.data.clima.TipoAlerta
import com.ssoma.app.data.clima.alertasDe
import com.ssoma.app.data.clima.cieloDe
import com.ssoma.app.data.clima.descripcionDe
import java.text.SimpleDateFormat
import java.util.Date

private val DegradadoDia = Brush.linearGradient(listOf(Color(0xFF3FA2FF), Color(0xFF1E73E8), Color(0xFF1259D6)))
private val DegradadoNoche = Brush.linearGradient(listOf(Color(0xFF3B4F86), Color(0xFF1E2B52), Color(0xFF14203F)))

private fun iconoCielo(codigo: Int, esDeDia: Boolean): ImageVector = when (cieloDe(codigo)) {
    Cielo.DESPEJADO -> if (esDeDia) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    Cielo.PARCIAL -> if (esDeDia) Icons.Rounded.WbCloudy else Icons.Rounded.NightsStay
    Cielo.NUBLADO, Cielo.NIEBLA -> Icons.Rounded.Cloud
    Cielo.LLOVIZNA -> Icons.Rounded.Grain
    Cielo.LLUVIA -> Icons.Rounded.Umbrella
    Cielo.NIEVE -> Icons.Rounded.AcUnit
    Cielo.TORMENTA -> Icons.Rounded.Thunderstorm
}

private fun colorIconoCielo(codigo: Int, esDeDia: Boolean): Color =
    if (cieloDe(codigo) == Cielo.DESPEJADO && esDeDia) Color(0xFFFFD34D) else Color.White

/** Tarjeta del clima de la obra + alertas de seguridad (menú principal). */
@Composable
fun TarjetaClima(estado: EstadoClima, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    val clima = estado.clima
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            clima != null -> {
                ClimaCompleto(clima)
                alertasDe(clima).forEach { alerta ->
                    Spacer(modifier = Modifier.height(10.dp))
                    FilaAlerta(alerta)
                }
            }
            estado.sinDatos -> AvisoSimple(
                icono = Icons.Rounded.CloudOff,
                texto = t("Clima no disponible sin conexión. Toca para reintentar."),
                onClick = onReintentar
            )
            else -> AvisoSimple(icono = null, texto = t("Obteniendo el clima de la obra..."), onClick = null)
        }
    }
}

@Composable
private fun ClimaCompleto(c: Clima) {
    val forma = RoundedCornerShape(22.dp)
    val hora = SimpleDateFormat("HH:mm", I18n.locale).format(Date(c.actualizado))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(elevacion = 12.dp, forma = forma)
            .clip(forma)
            .background(Superficie)
    ) {
        // Parte superior con degradado (día o noche)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (c.esDeDia) DegradadoDia else DegradadoNoche)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    t(c.obra),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(t("Actualizado $hora"), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        "${c.temperatura}",
                        color = Color.White,
                        fontSize = 50.sp,
                        lineHeight = 52.sp,
                        fontFamily = ArchivoExpandida,
                        fontWeight = FontWeight.Bold
                    )
                    Text("°C", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        t(descripcionDe(c.codigo, c.esDeDia)),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    // Una línea por dato: no se corta con letra grande
                    Text(
                        t("Sensación ${c.sensacion}°"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 1
                    )
                    Text(
                        t("Humedad ${c.humedad}%"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    iconoCielo(c.codigo, c.esDeDia),
                    contentDescription = t(descripcionDe(c.codigo, c.esDeDia)),
                    tint = colorIconoCielo(c.codigo, c.esDeDia),
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Metrica(Icons.Rounded.Air, "${c.viento} km/h", t("Viento"), Modifier.weight(1f))
                Metrica(Icons.Rounded.Speed, "${c.rafagas} km/h", t("Ráfagas"), Modifier.weight(1f))
                Metrica(Icons.Rounded.WaterDrop, "${c.probLluvia}%", t("Lluvia"), Modifier.weight(1f))
                Metrica(Icons.Rounded.LightMode, "${c.uv}", t("UV"), Modifier.weight(1f))
            }
        }
        // Próximas horas
        if (c.horas.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp)) {
                c.horas.forEach { h ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(h.hora, fontSize = 11.5.sp, color = TextMuted)
                        val soleado = cieloDe(h.codigo) == Cielo.DESPEJADO && h.esDeDia
                        Icon(
                            iconoCielo(h.codigo, h.esDeDia),
                            contentDescription = null,
                            tint = if (soleado) AccentAmber else AzulMarca,
                            modifier = Modifier.padding(vertical = 3.dp).size(21.dp)
                        )
                        Text("${h.temperatura}°", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tinta)
                    }
                }
            }
        }
    }
}

@Composable
private fun Metrica(icono: ImageVector, valor: String, etiqueta: String, modifier: Modifier) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(forma)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), forma)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        Text(valor, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
        Text(etiqueta, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, maxLines = 1)
    }
}

private data class EstiloAlerta(val icono: ImageVector, val claro: Color, val oscuro: Color)

private fun estiloDe(tipo: TipoAlerta): EstiloAlerta = when (tipo) {
    TipoAlerta.TORMENTA -> EstiloAlerta(Icons.Rounded.Thunderstorm, Color(0xFF9B8CFF), Color(0xFF5B4BDB))
    TipoAlerta.VIENTO -> EstiloAlerta(Icons.Rounded.Air, Color(0xFFFFAA55), Color(0xFFF06A0F))
    TipoAlerta.CALOR -> EstiloAlerta(Icons.Rounded.Thermostat, Color(0xFFFF8A5B), Color(0xFFE5502B))
    TipoAlerta.UV -> EstiloAlerta(Icons.Rounded.LightMode, Color(0xFFFF7A7A), Color(0xFFE5383B))
    TipoAlerta.LLUVIA -> EstiloAlerta(Icons.Rounded.Umbrella, Color(0xFF4F9BFF), Color(0xFF1259D6))
}

@Composable
private fun FilaAlerta(alerta: AlertaClima) {
    val estilo = estiloDe(alerta.tipo)
    val forma = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(estilo.oscuro.copy(alpha = 0.12f))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        PlacaIcono(estilo.icono, estilo.claro, estilo.oscuro, tamano = 36.dp, tamanoIcono = 20.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(t(alerta.titulo), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Tinta)
            Text(t(alerta.texto), fontSize = 12.5.sp, color = TextMuted, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun AvisoSimple(icono: ImageVector?, texto: String, onClick: (() -> Unit)?) {
    val forma = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sombraSuave(elevacion = 8.dp, forma = forma)
            .clip(forma)
            .background(Superficie)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = TextMuted, modifier = Modifier.size(22.dp))
        } else {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AzulMarca, strokeWidth = 2.dp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(texto, fontSize = 13.5.sp, color = TextMuted)
    }
}
