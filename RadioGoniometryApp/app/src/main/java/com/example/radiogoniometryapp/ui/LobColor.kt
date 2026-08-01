package com.example.radiogoniometryapp.ui

import androidx.compose.ui.graphics.Color

object LobColor {

    // Gera uma cor única para cada índice usando o ângulo de ouro
    // Garante máxima separação visual entre cores consecutivas
    fun forIndex(colorIndex: Int): Color {
        val hue = (colorIndex * 137.5f) % 360f
        return Color.hsl(hue, saturation = 0.65f, lightness = 0.58f)
    }

    // Converte para Int (Android) diretamente
    fun forIndexAsArgb(colorIndex: Int): Int {
        val color = forIndex(colorIndex)
        return android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
    }
}