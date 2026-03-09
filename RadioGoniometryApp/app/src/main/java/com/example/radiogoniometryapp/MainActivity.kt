package com.example.radiogoniometryapp

import com.example.radiogoniometryapp.ui.Map
import com.example.radiogoniometryapp.location.getCoordinates

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.radiogoniometryapp.location.Compass
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            val sharedPrefs = remember { getSharedPreferences("map_prefs", android.content.Context.MODE_PRIVATE) }

            // Store initial coordinates (Rotunda da Boavista)
            var latitude by remember {
                mutableStateOf(sharedPrefs.getFloat("last_latitude", 41.15813f).toDouble())
            }

            var longitude by remember {
                mutableStateOf(sharedPrefs.getFloat("last_longitude",-8.629149f).toDouble())
            }

            var locationFixed by remember { mutableStateOf(false) }

            var azimuth by remember { mutableStateOf(0f) }

            // Flag to prevent user from spamming the button
            var isLoading by remember { mutableStateOf(false) }

            var mapTrigger by remember { mutableStateOf(0) }

            LaunchedEffect(Unit) {
                getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
                    latitude = newLatitude
                    longitude = newLongitude
                    locationFixed = true

                    sharedPrefs.edit().putFloat("last_latitude", newLatitude.toFloat())
                                      .putFloat("last_longitude", newLongitude.toFloat()).apply()
                }
            }

            val compass = remember {
                Compass(this) { newAzimuth ->
                    if (abs(newAzimuth - azimuth) > 1.0f) {
                        azimuth = newAzimuth
                    }
                }
            }

            DisposableEffect(Unit) {
                compass.start()
                onDispose { compass.stop() }
            }

            // Box: object overlay (button over map)
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = azimuth,
                    showIcon = locationFixed,
                    mapTrigger = mapTrigger
                )

                Column(
                    modifier = Modifier.fillMaxSize().padding(bottom = 50.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    /*Text(text = "Lat: $latitude")
                    Text(text = "Lon: $longitude")

                    Spacer(modifier = Modifier.height(20.dp))*/

                    Button(
                        onClick = {
                            isLoading = true
                            getCoordinates(fusedLocationClient) { newLatitude, newLongitude ->
                                latitude = newLatitude
                                longitude = newLongitude
                                isLoading = false
                                mapTrigger++
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                        enabled = !isLoading
                    ) {
                        Text(if (isLoading) "Reading GPS..." else "Center Map to my Location")
                    }
                }
            }
        }
    }
}