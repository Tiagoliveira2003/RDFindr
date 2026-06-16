package com.example.radiogoniometryapp.ui

import android.graphics.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.radiogoniometryapp.R
import com.example.radiogoniometryapp.model.Measurement
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.*
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.example.radiogoniometryapp.utils.Triangulation
import org.osmdroid.views.overlay.Polygon

@Composable
fun Map(
    latitude: Double,
    longitude: Double,
    azimuth: Float,
    showIcon: Boolean,
    mapTrigger: Int,
    measurements: List<Measurement>,
    lineColors: List<Color>,
    modifier: Modifier = Modifier
) {
    // ===== [ MAP CONTEXT & STATE ] ====================================================================================
    val context = LocalContext.current
    val mapState = remember { mutableStateOf<MapView?>(null) }

    // ===== [ MAP ANIMATIONS / EFFECTS ] ===============================================================================
    // Responds to the "Center" button trigger
    LaunchedEffect(mapTrigger) {
        mapState.value?.let { mapView ->
            val targetPoint = GeoPoint(latitude, longitude)
            // controller animates position and zoom
            mapView.controller.animateTo(targetPoint, 19.0, 1000L)
        }
    }

    // ===== [ MAP RENDERER (OSMDROID) ] ================================================================================
    // AndroidView allows MapView integration in Compose
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                // Defines map images source (Mapnik is the standard)
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true) // Zoom with two fingers
                controller.setZoom(19.0)
                // Centers the map on the last known position
                controller.setCenter(GeoPoint(latitude, longitude))
                mapState.value = this
            }
        },
        modifier = modifier.fillMaxSize(),
        update = { mapView ->

            // Remove old lines and measurements
            mapView.overlays.removeIf { it is Polyline }
            mapView.overlays.removeIf { it is Marker }
            mapView.overlays.removeIf { it is Polygon }

            val lineMarker = ContextCompat.getDrawable(context, R.drawable.line_marker)

            // Render measurements (fixed LOBs)
            measurements.forEachIndexed { index, measurement ->
                val start = GeoPoint(measurement.lat, measurement.lon)
                val end = calculateEndPoint(start, measurement.azimuth.toDouble(), 50.0)

                // Color conversion (Compose -> Android)
                val composeColor = lineColors[index % lineColors.size]
                val androidColor = android.graphics.Color.argb(
                    (composeColor.alpha * 255).toInt(),
                    (composeColor.red * 255).toInt(),
                    (composeColor.green * 255).toInt(),
                    (composeColor.blue * 255).toInt()
                )

                // Draw line (LOB)
                val frozenLine = Polyline(mapView).apply {
                    setPoints(listOf(start, end))
                    outlinePaint.color = androidColor
                    outlinePaint.strokeWidth = 8f
                }
                mapView.overlays.add(frozenLine)

                // Draw marker at origin
                if (lineMarker != null) {
                    val startMarker = Marker(mapView).apply {
                        position = start
                        title = "LOB ${index + 1}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                        val size = 50
                        val bitmap = createBitmap(size, size)
                        val canvas = Canvas(bitmap)
                        lineMarker.setBounds(0, 0, canvas.width, canvas.height)
                        lineMarker.draw(canvas)
                        icon = bitmap.toDrawable(context.resources)
                        // Marker gets line color
                        icon.setTint(androidColor)
                    }
                    mapView.overlays.add(startMarker)
                }
            }

            val intersectionPoints = Triangulation.calculateAllIntersections(measurements)

            if (intersectionPoints.size >= 3) {
                val polygonArea = Polygon(mapView).apply {
                    points = intersectionPoints
                    fillPaint.color = android.graphics.Color.argb(120, 255, 193, 7)
                    outlinePaint.color = android.graphics.Color.argb(180, 255, 193, 7)
                    outlinePaint.strokeWidth = 3f
                }
                mapView.overlays.add(polygonArea)
            }

            // Render current position (live LOB)
            if (showIcon) {
                val currentPoint = GeoPoint(latitude, longitude)
                val dynamicEnd = calculateEndPoint(currentPoint, azimuth.toDouble(), 50.0)

                // Draw live red line
                val dynamicLine = Polyline(mapView).apply {
                    setPoints(listOf(currentPoint, dynamicEnd))
                    outlinePaint.color = android.graphics.Color.RED
                    outlinePaint.strokeWidth = 8f
                }
                mapView.overlays.add(dynamicLine)

                // Draw current position icon
                val currentPositionIcon = ContextCompat.getDrawable(context, R.drawable.baseline_arrow_circle_up_24)
                if (currentPositionIcon != null) {
                    val arrowMarker = Marker(mapView).apply {
                        position = currentPoint
                        rotation = -azimuth
                        // Define anchor so the marker does not float when zooming the map
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                        val size = 120
                        val bitmap = createBitmap(size, size)
                        val canvas = Canvas(bitmap)
                        currentPositionIcon.setBounds(0, 0, canvas.width, canvas.height)
                        currentPositionIcon.draw(canvas)
                        icon = bitmap.toDrawable(context.resources)
                    }
                    mapView.overlays.add(arrowMarker)
                }

            } else {
                // If the signal is not fixed, removes every marker
                mapView.overlays.clear()
            }
            // Force visual update
            mapView.invalidate()
        }
    )
}

// ===== [ MATHEMATICAL UTILS ] =========================================================================================
// Calculates a destination point given a start point, an azimuth and a distance
// Haversine formula approach for geographic coordinates
fun calculateEndPoint(start: GeoPoint, azimuth: Double, distanceInKm: Double): GeoPoint {
    val radius = 6371.0 // Earth radius in km
    val lat1 = Math.toRadians(start.latitude)
    val lon1 = Math.toRadians(start.longitude)
    val brng = Math.toRadians(azimuth)

    val lat2 = asin(sin(lat1) * cos(distanceInKm / radius) +
            cos(lat1) * sin(distanceInKm / radius) * cos(brng))

    val lon2 = lon1 + atan2(sin(brng) * sin(distanceInKm / radius) * cos(lat1),
            cos(distanceInKm / radius) - sin(lat1) * sin(lat2))

    return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lon2))
}