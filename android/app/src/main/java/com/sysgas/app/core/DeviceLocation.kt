package com.sysgas.app.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Ubicación actual con el GPS del sistema (sin Google Play Services). Devuelve null si no hay
 * permiso, el GPS está apagado o no se obtiene una lectura en 15 s.
 */
object DeviceLocation {

    @SuppressLint("MissingPermission") // El llamador pide el permiso antes; si falta, se devuelve null.
    suspend fun current(context: Context): Location? {
        val manager = ContextCompat.getSystemService(context, LocationManager::class.java) ?: return null
        val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            ?: return null

        return try {
            withTimeoutOrNull(15_000) {
                suspendCancellableCoroutine { cont ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = android.os.CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { loc ->
                            if (cont.isActive) cont.resume(loc ?: manager.getLastKnownLocation(provider))
                        }
                    } else {
                        val listener = object : android.location.LocationListener {
                            override fun onLocationChanged(location: Location) {
                                manager.removeUpdates(this)
                                if (cont.isActive) cont.resume(location)
                            }

                            @Deprecated("Requerido en API < 29")
                            override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) = Unit
                            override fun onProviderDisabled(provider: String) {
                                manager.removeUpdates(this)
                                if (cont.isActive) cont.resume(null)
                            }
                        }
                        cont.invokeOnCancellation { manager.removeUpdates(listener) }
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(provider, listener, context.mainLooper)
                    }
                }
            }
        } catch (_: SecurityException) {
            null
        }
    }
}
