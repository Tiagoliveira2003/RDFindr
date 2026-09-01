package com.example.radiogoniometryapp.ui.map

import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

class MapObjects {

    // ---------- Dynamic ----------
    var currentPositionMarker: Marker? = null
    var currentDirectionLine: Polyline? = null

    // ---------- Static ----------
    val lobLines = mutableListOf<Polyline>()
    val lobMarkers = mutableListOf<Marker>()
    val intersectionMarkers = mutableListOf<Marker>()

    var estimatedMarker: Marker? = null
    var probableArea: Polygon? = null

    fun clearStatic(mapView: MapView) {

        lobLines.forEach(mapView.overlays::remove)
        lobMarkers.forEach(mapView.overlays::remove)
        intersectionMarkers.forEach(mapView.overlays::remove)

        probableArea?.let(mapView.overlays::remove)
        estimatedMarker?.let(mapView.overlays::remove)

        lobLines.clear()
        lobMarkers.clear()
        intersectionMarkers.clear()

        probableArea = null
        estimatedMarker = null
    }

    fun clearDynamic(mapView: MapView) {

        currentDirectionLine?.let(mapView.overlays::remove)
        currentPositionMarker?.let(mapView.overlays::remove)

        currentDirectionLine = null
        currentPositionMarker = null
    }
}