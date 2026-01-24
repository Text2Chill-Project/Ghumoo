package org.kashi.ghumoo.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import org.kashi.ghumoo.data.model.Location
import kotlin.coroutines.resume

private lateinit var appContext: Context

fun initLocationService(context: Context) {
    appContext = context.applicationContext
}

actual suspend fun getCurrentLocation(): Location? {
    if (!::appContext.isInitialized) {
        return null
    }
    
    if (!hasLocationPermission()) {
        return null
    }

    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(appContext)
    val cancellationToken = CancellationTokenSource()

    return suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            cancellationToken.cancel()
        }
        
        try {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationToken.token
            ).addOnSuccessListener { location ->
                if (location != null) {
                    continuation.resume(
                        Location(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            name = "",
                            address = ""
                        )
                    )
                } else {
                    continuation.resume(null)
                }
            }.addOnFailureListener {
                continuation.resume(null)
            }
        } catch (e: SecurityException) {
            continuation.resume(null)
        }
    }
}

private fun hasLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}