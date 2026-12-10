package com.ssoma.app.core.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ssoma.app.core.ui.theme.BlueDark

// Guarda los trazos de la firma para poder dibujarlos y exportarlos como imagen
class FirmaState {
    val trazos = mutableStateListOf<List<Offset>>()
    var tamano by mutableStateOf(IntSize.Zero)
    var grosorPx = 6f

    val estaVacia: Boolean get() = trazos.isEmpty()

    fun limpiar() = trazos.clear()

    // PNG con fondo blanco del mismo tamaño que el recuadro en pantalla
    fun aBitmap(): Bitmap? {
        if (estaVacia || tamano.width == 0 || tamano.height == 0) return null
        val bitmap = Bitmap.createBitmap(tamano.width, tamano.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint().apply {
            color = android.graphics.Color.rgb(0x00, 0x4C, 0x99)
            style = Paint.Style.STROKE
            strokeWidth = grosorPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        trazos.forEach { trazo ->
            val path = android.graphics.Path()
            trazo.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            canvas.drawPath(path, paint)
        }
        return bitmap
    }
}

@Composable
fun rememberFirmaState(): FirmaState = remember { FirmaState() }

@Composable
fun SignaturePad(
    state: FirmaState,
    modifier: Modifier = Modifier,
    color: Color = BlueDark
) {
    var trazoActual by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Canvas(
        modifier = modifier
            .onSizeChanged { state.tamano = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { trazoActual = listOf(it) },
                    onDrag = { change, _ ->
                        change.consume()
                        trazoActual = trazoActual + change.position
                    },
                    onDragEnd = {
                        state.trazos.add(trazoActual)
                        trazoActual = emptyList()
                    },
                    onDragCancel = { trazoActual = emptyList() }
                )
            }
    ) {
        state.grosorPx = 2.5.dp.toPx()
        val estilo = Stroke(width = state.grosorPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        (state.trazos + listOf(trazoActual)).forEach { trazo ->
            if (trazo.size < 2) return@forEach
            val path = Path().apply {
                moveTo(trazo.first().x, trazo.first().y)
                trazo.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color, style = estilo)
        }
    }
}
