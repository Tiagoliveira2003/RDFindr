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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@SuppressLint("DefaultLocale")
@Composable
fun PositionPanel(
    latitude: Double,
    longitude: Double,
    azimuth: Float,
    textStyle: TextStyle
) {
    InfoPanel {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "Current Position:",
                style = textStyle.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    lineHeight = 22.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Lat: ${String.format("%.5f", latitude)}",
                style = textStyle.copy(
                    color = Color.Gray,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Lon: ${String.format("%.5f", longitude)}",
                style = textStyle.copy(
                    color = Color.Gray,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Az: ${String.format("%.1f", ((azimuth % 360f) + 360f) % 360f)}º",
                style = textStyle.copy(
                    color = Color.Red,
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
            )
        }
    }
}