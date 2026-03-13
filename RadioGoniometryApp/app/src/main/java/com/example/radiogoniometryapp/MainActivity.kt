package com.example.radiogoniometryapp

import com.example.radiogoniometryapp.ui.Map
import com.example.radiogoniometryapp.location.getCoordinates

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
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
import com.example.radiogoniometryapp.model.Measurement
import com.google.android.gms.location.LocationServices
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val measurementColors = listOf(
            Color.Blue, Color.Green, Color.Magenta, Color.Cyan, Color.Yellow, Color.DarkGray
        )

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

            val capturedMeasurements = remember { mutableStateListOf<Measurement>()}

            // Box: object overlay (button over map)
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = azimuth,
                    showIcon = locationFixed,
                    mapTrigger = mapTrigger,
                    measurements = capturedMeasurements
                )

                // Information column
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopStart)
                ) {
                    // Show current azimuth
                    Text(
                        text = "Azimuth: ${String.format("%.1f", azimuth)}º",
                        color = Color.Red,
                        style = androidx.compose.ui.text.TextStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    )

                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))

                    // Show list of captured measurements
                    capturedMeasurements.forEachIndexed { index, measurement ->
                        val color = measurementColors[index % measurementColors.size]
                        Text(
                            text = "LOB ${index + 1}: ${String.format("%.1f", measurement.azimuth)}º",
                            color = color
                        )
                    }
                }

                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 50.dp, start = 10.dp, end = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Button(
                        onClick = {
                            capturedMeasurements.clear()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text("Clear")
                    }

                    Button(
                        onClick = {
                            if (locationFixed) {
                                capturedMeasurements.add(Measurement(latitude, longitude, azimuth))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Blue)
                    ) {
                        Text ("Draw Line")
                    }

                    Button(
                        onClick = { mapTrigger++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00))
                    ) {
                        Text("Center")
                    }
                }
            }
        }
    }
}