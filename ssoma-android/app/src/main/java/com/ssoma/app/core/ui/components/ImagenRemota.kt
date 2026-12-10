package com.ssoma.app.core.ui.components

import com.ssoma.app.core.i18n.t

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.ssoma.app.SSOMAApp
import com.ssoma.app.core.ui.theme.BorderGray
import com.ssoma.app.core.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

// Carga liviana de imágenes del servidor (/uploads/...) sin librerías extra.
object CargadorImagenes {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // Caché en memoria de ~1/8 de la RAM disponible para la app, medida en KB
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    // "/uploads/epp/x.jpg" -> "http://localhost:3000/uploads/epp/x.jpg"
    // (la URL base de la API termina en /api/, los archivos se sirven fuera de /api)
    fun urlCompleta(ruta: String): String {
        if (ruta.startsWith("http")) return ruta
        val base = SSOMAApp.instance.sessionManager.getServerBaseUrl()
            .trimEnd('/')
            .removeSuffix("/api")
        return base + (if (ruta.startsWith("/")) ruta else "/$ruta")
    }

    suspend fun cargar(ruta: String, maxLado: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        val url = urlCompleta(ruta)
        cache.get(url)?.let { return@withContext it }
        runCatching {
            cliente.newCall(Request.Builder().url(url).build()).execute().use { respuesta ->
                if (!respuesta.isSuccessful) return@use null
                decodificarReducido(respuesta.body?.bytes() ?: return@use null, maxLado)
            }
        }.getOrNull()?.also { cache.put(url, it) }
    }

    // "data:image/png;base64,AAAA" (como se guarda la firma) -> Bitmap
    fun desdeDataUrl(dataUrl: String): Bitmap? = runCatching {
        val bytes = Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    // Reduce la imagen al decodificarla para no llenar la memoria con fotos de 12 MP
    private fun decodificarReducido(bytes: ByteArray, maxLado: Int): Bitmap? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, limites)
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / (muestra * 2) >= maxLado) muestra *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = muestra })
    }
}

// Muestra una imagen del servidor con indicador de carga y un ícono si falla
@Composable
fun ImagenRemota(
    ruta: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fondo: Color = BorderGray
) {
    // null = cargando, Result.failure = error
    val estado by produceState<Result<Bitmap>?>(initialValue = null, ruta) {
        value = CargadorImagenes.cargar(ruta)?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException(t("No se pudo cargar")))
    }

    Box(modifier = modifier.background(fondo), contentAlignment = Alignment.Center) {
        val resultado = estado
        when {
            resultado == null -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            resultado.isSuccess -> Image(
                bitmap = resultado.getOrThrow().asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.matchParentSize()
            )
            else -> Icon(Icons.Default.BrokenImage, contentDescription = t("No se pudo cargar la imagen"), tint = TextMuted)
        }
    }
}
