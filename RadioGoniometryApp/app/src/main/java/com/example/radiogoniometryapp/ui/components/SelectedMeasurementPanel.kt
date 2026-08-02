package com.example.radiogoniometryapp.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.radiogoniometryapp.model.Measurement

@SuppressLint("DefaultLocale")
@Composable
fun SelectedMeasurementPanel(
    selectedMeasurement: Measurement,
    measurements: List<Measurement>,
    measurementColors: (Int) -> Color,
    textStyle: TextStyle
) {
    val lobIndex = measurements.indexOf(selectedMeasurement)

    val titleColor =
        if (lobIndex != -1) measurementColors(selectedMeasurement.colorIndex) else Color.Red

    InfoPanel {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (lobIndex != -1) "Selected LOB ${lobIndex + 1}:" else "Selected LOB:",
                style = textStyle.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    color = titleColor
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Lat: ${String.format("%.5f", selectedMeasurement.lat)}",
                style = textStyle.copy(
                    color = Color.DarkGray,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Lon: ${String.format("%.5f", selectedMeasurement.lon)}",
                style = textStyle.copy(
                    color = Color.DarkGray,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Az: ${
                    String.format(
                        "%.5f",
                        ((selectedMeasurement.azimuth % 360f) + 360f) % 360f
                    )
                }º",
                style = textStyle.copy(
                    color = titleColor,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )
        }
    }
}