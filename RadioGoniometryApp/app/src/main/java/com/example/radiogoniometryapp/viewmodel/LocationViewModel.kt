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

    private var compass: Compass? = null

    private var locationCallback: LocationCallback? = null
    private var fusedLocationClient: FusedLocationProviderClient? = null

    fun updateLocation(latitude: Double, longitude: Double) {
        this.latitude = latitude
        this.longitude = longitude
        locationFixed = true
    }

    fun centerOnStartup() {
        if (!hasCenteredOnStartup) {
            mapTrigger++
            hasCenteredOnStartup = true
        }
    }

    fun updateAzimuth(newAzimuth: Float) {
        val now = System.currentTimeMillis()

        if (now - lastUpdateTime >= 1000L) {
            rawAzimuth = newAzimuth
            lastUpdateTime = now
        }
    }

    fun centerMap() {
        mapTrigger++
    }

    fun loadLastLocation(sharedPrefs: SharedPreferences) {
        latitude = sharedPrefs.getFloat("last_latitude", 41.15813f).toDouble()
        longitude = sharedPrefs.getFloat("last_longitude", -8.629149f).toDouble()
    }

    fun saveLocation(sharedPrefs: SharedPreferences) {
        sharedPrefs.edit()
            .putFloat("last_latitude", latitude.toFloat())
            .putFloat("last_longitude", longitude.toFloat())
            .apply()
    }

    fun initializeLocation(
        fusedLocationClient: FusedLocationProviderClient,
        sharedPrefs: SharedPreferences
    ) {
        if (locationCallback != null) return

        this.fusedLocationClient = fusedLocationClient
        loadLastLocation(sharedPrefs)

        locationCallback = getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
            updateLocation(newLatitude, newLongitude)
            centerOnStartup()
            saveLocation(sharedPrefs)
        }

        /*getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
            updateLocation(newLatitude, newLongitude)
            centerOnStartup()
            saveLocation(sharedPrefs)
        }*/
    }

    fun stopLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient?.removeLocationUpdates(it)
        }
        locationCallback = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
    }

    fun initializeCompass(context: Context) {
        if (compass != null) return

        compass = Compass(context) { newAzimuth ->
            updateAzimuth(newAzimuth)
        }.also {
            it.start()
        }
    }

    fun stopCompass() {
        compass?.stop()
        compass = null
    }
}