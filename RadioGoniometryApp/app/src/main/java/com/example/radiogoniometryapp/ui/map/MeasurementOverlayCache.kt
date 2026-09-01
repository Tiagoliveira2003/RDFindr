package com.example.radiogoniometryapp.ui.map

import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

data class MeasurementOverlay(
    val line: Polyline,
    val marker: Marker,
    var markerSize: Int
)

object MeasurementOverlayCache {
    val overlays = mutableMapOf<Long, MeasurementOverlay>()

    fun clear() { overlays.clear() }
}