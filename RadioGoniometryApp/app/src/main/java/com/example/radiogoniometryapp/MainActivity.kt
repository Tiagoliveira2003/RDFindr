package com.example.radiogoniometryapp

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create an object that communicates with the GPS hardware
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            // Store initial coordinates (Rotunda da Boavista)
            var latitude by remember { mutableStateOf(41.158132) }
            var longitude by remember { mutableStateOf(-8.629149) }

            // Flag to prevent user from spamming the button
            var isLoading by remember { mutableStateOf(false) }

            // Box: object overlay (button over map)
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                MapTest(latitude = latitude, longitude = longitude)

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

@SuppressLint("MissingPermission")
fun getCoordinates(
    client: com.google.android.gms.location.FusedLocationProviderClient,
    onResult: (Double, Double) -> Unit
) {
    client.getCurrentLocation(
        Priority.PRIORITY_HIGH_ACCURACY,
        CancellationTokenSource().token
    ).addOnSuccessListener { location ->
        if (location != null) {
            onResult(location.latitude, location.longitude)
        }
    }
}