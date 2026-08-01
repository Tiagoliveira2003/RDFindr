package com.example.radiogoniometryapp.model

import org.osmdroid.util.GeoPoint

data class EstimatedTarget(val position: GeoPoint, val confidence: Double)