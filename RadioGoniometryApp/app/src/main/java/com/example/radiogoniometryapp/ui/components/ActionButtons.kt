package com.example.radiogoniometryapp.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.radiogoniometryapp.R
import com.example.radiogoniometryapp.model.Measurement

private val ActionShape = RoundedCornerShape(8.dp)

@Composable
fun ActionButtons(
    selectedMeasurement: Measurement?,
    capturedMeasurements: List<Measurement>,
    onAddMeasurement: (Measurement) -> Unit,
    locationFixed: Boolean,
    latitude: Double,
    longitude: Double,
    rawAzimuth: Float,
    onDeleteMeasurement: (Measurement) -> Unit,
    onCenterMap: () -> Unit,
    context: Context
) {
    val usedIndices = capturedMeasurements.map { it.colorIndex }.toSet()
    val nextColorIndex = generateSequence(0) { it + 1 }.first { it !in usedIndices }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 20.dp, bottom = 48.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedMeasurement != null) {
                Button(
                    onClick = {
                        onDeleteMeasurement(selectedMeasurement)
                        Toast.makeText(
                            context,
                            "LOB removed.",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.size(40.dp),
                    shape = ActionShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF616161)),
                    contentPadding = PaddingValues(0.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.erase_lob_icon),
                        contentDescription = "Erase LOB",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Button(
                onClick = onCenterMap,
                modifier = Modifier.size(40.dp),
                shape = ActionShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C00)),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.center_map_icon),
                    contentDescription = "Center Map to Current Position",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            FloatingActionButton(
                onClick = {
                    if (locationFixed) {
                        onAddMeasurement(
                            Measurement(
                                lat = latitude,
                                lon = longitude,
                                azimuth = rawAzimuth,
                                colorIndex = nextColorIndex,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                },
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(10.dp),
                containerColor = Color(0xFF1565C0),
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.draw_icon),
                    contentDescription = "Draw LOB",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}