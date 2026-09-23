package com.example.radiogoniometryapp.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.radiogoniometryapp.location.Compass
import com.example.radiogoniometryapp.location.getCoordinates
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback

class LocationViewModel : ViewModel() {

    // =============================================================================================
    // STATE
    // =============================================================================================

    var latitude by mutableDoubleStateOf(41.15813)
        private set

    var longitude by mutableDoubleStateOf(-8.629149)
        private set

    var rawAzimuth by mutableFloatStateOf(0f)
        private set

    var locationFixed by mutableStateOf(false)
        private set

    var mapTrigger by mutableIntStateOf(0)
        private set

    var hasCenteredOnStartup by mutableStateOf(false)
        private set

    private var lastUpdateTime by mutableLongStateOf(0L)

    // =============================================================================================
    // SENSORS & LOCATION CLIENT
    // =============================================================================================

    private var compass: Compass? = null
    private var locationCallback: LocationCallback? = null
    private var fusedLocationClient: FusedLocationProviderClient? = null

    // =============================================================================================
    // LOCATION
    // =============================================================================================

    fun updateLocation(latitude: Double, longitude: Double) {
        this.latitude = latitude
        this.longitude = longitude
        locationFixed = true
    }

    fun loadLastLocation(sharedPrefs: SharedPreferences) {
        // Restores last known location from persistent storage
        latitude = sharedPrefs.getFloat("last_latitude", 41.15813f).toDouble()
        longitude = sharedPrefs.getFloat("last_longitude", -8.629149f).toDouble()
    }

    fun saveLocation(sharedPrefs: SharedPreferences) {
        // Persists the current position for restoration on next launch
        sharedPrefs.edit()
            .putFloat("last_latitude", latitude.toFloat())
            .putFloat("last_longitude", longitude.toFloat())
            .apply()
    }

    fun initializeLocation(
        fusedLocationClient: FusedLocationProviderClient,
        sharedPrefs: SharedPreferences
    ) {
        if (locationCallback != null) return // Prevent duplicate registration

        this.fusedLocationClient = fusedLocationClient
        loadLastLocation(sharedPrefs)

        locationCallback = getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
            updateLocation(newLatitude, newLongitude)
            centerOnStartup()
            saveLocation(sharedPrefs)
        }
    }

    fun stopLocationUpdates() {
        // Unregisters the location callback to stop receiving GPS updates
        locationCallback?.let { fusedLocationClient?.removeLocationUpdates(it) }
        locationCallback = null
    }

    // =============================================================================================
    // COMPASS
    // =============================================================================================

    fun updateAzimuth(newAzimuth: Float) {
        val now = System.currentTimeMillis()

        // Triggers azimuth updates once per second to reduce UI recomposition frequency
        if (now - lastUpdateTime >= 1000L) {
            rawAzimuth = newAzimuth
            lastUpdateTime = now
        }
    }

    fun initializeCompass(context: Context) {
        if (compass != null) return // Prevent duplicate initialization

        compass = Compass(context) { newAzimuth -> updateAzimuth(newAzimuth) }.also { it.start() }
    }

    fun stopCompass() {
        compass?.stop()
        compass = null
    }

    // =============================================================================================
    // MAP
    // =============================================================================================

    fun centerOnStartup() {
        // Centers the map on the first GPS fix receives after launch
        if (!hasCenteredOnStartup) {
            mapTrigger++
            hasCenteredOnStartup = true
        }
    }

    fun centerMap() {
        mapTrigger++
    }

    // =============================================================================================
    // LIFECYCLE
    // =============================================================================================

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
    }
}