package com.example.radiogoniometryapp.ui.components.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun InfoPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(6.dp, RoundedCornerShape(8.dp))
                .background(Color(0xFFF3F3F3).copy(alpha = 0.8f), RoundedCornerShape(8.dp))
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF3F3F3).copy(alpha = 0.8f))
        ) {
            content()
        }
    }
}