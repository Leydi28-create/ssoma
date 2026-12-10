package com.ssoma.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import androidx.core.os.CancellationSignal
import kotlin.coroutines.resume

object LocationHelper {

    private const val TIMEOUT_MS = 12_000L

    val PERMISOS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun tienePermiso(context: Context): Boolean =
        PERMISOS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    fun gpsActivado(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    // 1) Google Play Services  2) GPS / red del sistema  3) última ubicación conocida.
    // El paso 2 cubre celulares sin servicios de Google o cuando Fused no devuelve nada.
    suspend fun obtenerUbicacion(context: Context): Location? {
        if (!tienePermiso(context)) return null
        return runCatching { desdeFused(context) }.getOrNull()
            ?: desdeSistema(context)
            ?: ultimaConocida(context)
    }

    @SuppressLint("MissingPermission")
    private suspend fun desdeFused(context: Context): Location? = withTimeoutOrNull(TIMEOUT_MS) {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
            ?: client.lastLocation.await()
    }

    @SuppressLint("MissingPermission")
    private suspend fun desdeSistema(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val proveedores = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        for (proveedor in proveedores) {
            val ubicacion = withTimeoutOrNull(TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    val cancelacion = CancellationSignal()
                    cont.invokeOnCancellation { cancelacion.cancel() }
                    LocationManagerCompat.getCurrentLocation(
                        manager, proveedor, cancelacion, ContextCompat.getMainExecutor(context)
                    ) { cont.resume(it) }
                }
            }
            if (ubicacion != null) return ubicacion
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun ultimaConocida(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }
}
