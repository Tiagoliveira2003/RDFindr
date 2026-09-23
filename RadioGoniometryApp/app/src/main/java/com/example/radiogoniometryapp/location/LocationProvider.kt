package com.example.radiogoniometryapp.location

import android.annotation.SuppressLint
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

// Registers continuous GPS location updates using FusedLocationProviderClient.
// Returns the LocationCallback so the caller can unregister it when no longer needed.
// Permissions are assumed to be granted before this function is called.
@SuppressLint("MissingPermission")
fun getCoordinates(
    client: FusedLocationProviderClient,
    onResult: (Double, Double) -> Unit
): LocationCallback {

    // ===== [ REQUEST CONFIGURATION ] =============================================================
    // High accuracy mode; updates at most every 500ms , target interval of 1 second
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
        .setMinUpdateIntervalMillis(500L)
        .build()

    // ===== [ CALLBACK] ===========================================================================
    val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            onResult(location.latitude, location.longitude)
        }
    }

    client.requestLocationUpdates(request, callback, Looper.getMainLooper())

    return callback
}