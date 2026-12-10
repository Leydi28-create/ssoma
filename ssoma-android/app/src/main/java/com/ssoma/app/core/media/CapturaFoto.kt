package com.ssoma.app.core.media

import com.ssoma.app.core.i18n.t

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Devuelve una función que abre la cámara (pidiendo el permiso si hace falta)
// y entrega la foto ya reducida y enderezada en onFoto.
@Composable
fun rememberCapturaFoto(onFoto: (Bitmap?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = fotoUri
        if (ok && uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) { ImageUtils.cargarBitmapReducido(context, uri) }
                onFoto(bitmap)
            }
        }
    }

    fun abrirCamara() {
        val uri = ImageUtils.crearUriTemporal(context)
        fotoUri = uri
        camara.launch(uri)
    }

    // Como la app declara CAMERA (escáner QR), Android exige el permiso también para la cámara del sistema
    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) abrirCamara()
        else Toast.makeText(context, t("Se necesita el permiso de cámara para tomar la foto"), Toast.LENGTH_SHORT).show()
    }

    return {
        val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (concedido) abrirCamara() else permisoCamara.launch(Manifest.permission.CAMERA)
    }
}
