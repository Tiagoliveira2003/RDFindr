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
fun MeasurementsPanel(
    measurements: List<Measurement>,
    measurementColors: (Int) -> Color,
    textStyle: TextStyle
) {
    InfoPanel {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Measurements:",
                style = textStyle.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    lineHeight = 22.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (measurements.isEmpty()) {
                Text(
                    text = "Start Measuring",
                    style = textStyle.copy(
                        color = Color.Gray,
                        fontSize = 16.sp,
                        lineHeight = 19.sp
                    )
                )
            }

            // Show list of captured measurements
            measurements.forEachIndexed { index, measurement ->
                val color = measurementColors(measurement.colorIndex)

                Text(
                    text = "LOB ${index + 1}: ${
                        String.format("%.1f", ((measurement.azimuth % 360f) + 360f) % 360f)
                    }º",
                    color = color,
                    style = textStyle.copy(fontSize = 16.sp, lineHeight = 19.sp)
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}