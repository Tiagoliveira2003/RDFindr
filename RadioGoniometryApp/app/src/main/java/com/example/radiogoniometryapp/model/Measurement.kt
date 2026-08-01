package com.example.radiogoniometryapp.model

data class Measurement(
    val lat: Double,
    val lon: Double,
    val azimuth: Float,
    val colorIndex: Int,
    val timestamp: Long = 0L
)