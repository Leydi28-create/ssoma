package com.ssoma.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

object ImageUtils {

    // Archivo temporal donde la app de cámara escribe la foto (ver res/xml/file_paths.xml)
    fun crearUriTemporal(context: Context): Uri {
        val carpeta = File(context.cacheDir, "fotos").apply { mkdirs() }
        val archivo = File.createTempFile("foto_", ".jpg", carpeta)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
    }

    // Carga la foto reducida a maxLado px y corrige la rotación según EXIF
    fun cargarBitmapReducido(context: Context, uri: Uri, maxLado: Int = 1280): Bitmap? {
        val resolver = context.contentResolver

        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        if (limites.outWidth <= 0) return null

        var muestreo = 1
        while (maxOf(limites.outWidth, limites.outHeight) / (muestreo * 2) >= maxLado) muestreo *= 2

        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = muestreo })
        } ?: return null

        // inSampleSize solo reduce en potencias de 2; este paso deja el lado mayor exacto en maxLado
        val escala = minOf(1f, maxLado.toFloat() / maxOf(bitmap.width, bitmap.height))
        val grados = resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        if (escala == 1f && grados == 0) return bitmap

        val matriz = Matrix().apply {
            postScale(escala, escala)
            postRotate(grados.toFloat())
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true)
    }

    // "data:image/...;base64,..." listo para enviar a la API
    fun aDataUrl(bitmap: Bitmap, formato: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG, calidad: Int = 80): String {
        val salida = ByteArrayOutputStream()
        bitmap.compress(formato, calidad, salida)
        val mime = if (formato == Bitmap.CompressFormat.PNG) "image/png" else "image/jpeg"
        return "data:$mime;base64," + Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
    }
}
