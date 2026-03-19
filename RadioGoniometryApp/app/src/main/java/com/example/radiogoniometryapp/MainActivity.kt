package com.example.radiogoniometryapp

import com.example.radiogoniometryapp.ui.Map
import com.example.radiogoniometryapp.location.getCoordinates

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            Color(0xFF69BCFF),
            Color(0xFF7EC982),
            Color(0xFFF081E1),
            Color(0xFFFFB74D),
            Color(0xFFBC70D8),
            Color(0xFFAEB1B4)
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
            
            val textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.Black
            )

            Box(modifier = Modifier.fillMaxSize()) {
                Map(
                    latitude = latitude,
                    longitude = longitude,
                    azimuth = azimuth,
                    showIcon = locationFixed,
                    mapTrigger = mapTrigger,
                    measurements = capturedMeasurements,
                    lineColors = measurementColors
                )

                // LOB (Line of Bearing) column (left column)
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopStart)
                        .background(
                            color = Color(0xFFF3F3F3).copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Measurements:",
                        style = textStyle.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (capturedMeasurements.isEmpty()) {
                        Text(
                            text = "Start Measuring",
                            style = textStyle.copy(color = Color.Gray)
                        )
                    }

                    // Show list of captured measurements
                    capturedMeasurements.forEachIndexed { index, measurement ->
                        val color = measurementColors[index % measurementColors.size]
                        Text(
                            text = "LOB ${index + 1}: ${String.format("%.1f", measurement.azimuth)}º",
                            color = color,
                            style = textStyle
                                /*shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    offset = Offset(1f, 1f),
                                    blurRadius = 1f
                                )*/
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }

                // Position column (right column)
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopEnd)
                        .background(
                            color = Color(0xFFF3F3F3).copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Current Position:",
                        style = textStyle.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Lat: ${String.format("%.5f", latitude)}",
                        style = textStyle.copy(color = Color.Gray)
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Lon: ${String.format("%.5f", longitude)}",
                        style = textStyle.copy(color = Color.Gray)
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Az: ${String.format("%.1f", azimuth)}º",
                        style = textStyle.copy(color = Color.Red)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = 50.dp,
                            start = 10.dp,
                            end = 10.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Button(
                        onClick = { capturedMeasurements.clear() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text("Clear")
                    }

                    Button(
                        onClick = {
                            if (capturedMeasurements.isNotEmpty()) {
                                capturedMeasurements.removeAt(capturedMeasurements.size - 1)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text("Undo")
                    }

                    Button(
                        onClick = {
                            if (locationFixed) {
                                capturedMeasurements.add(Measurement(latitude, longitude, azimuth))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Blue),
                        modifier = Modifier
                            .weight(1.2f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text ("Draw")
                    }

                    Button(
                        onClick = { mapTrigger++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text("Center")
                    }
                }
            }
        }
    }
}