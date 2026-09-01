package com.example.radiogoniometryapp.ui.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

object LobColor {

    // Gera uma cor única para cada índice usando o ângulo de ouro
    // Garante máxima separação visual entre cores consecutivas
    fun forIndex(colorIndex: Int): Color {
        val hue = (colorIndex * 137.5f) % 360f
        val saturation = 0.45f + ((colorIndex % 4) * 0.10f)
        var lightness = 0.38f + ((colorIndex % 3) * 0.07f)

        if (hue in 40f..160f) {
            lightness = (lightness - 0.08f).coerceAtLeast(0.32f)
        }
        return Color.hsl(hue = hue, saturation = saturation, lightness = lightness)
    }

    // Converte para Int (Android) diretamente
    fun forIndexAsArgb(colorIndex: Int): Int {
        return forIndex(colorIndex).toArgb()
    }
}