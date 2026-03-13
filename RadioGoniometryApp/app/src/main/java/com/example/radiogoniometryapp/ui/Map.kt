package com.example.radiogoniometryapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.radiogoniometryapp.R
import com.example.radiogoniometryapp.model.Measurement
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.*

@Composable
fun Map(
    latitude: Double,
    longitude: Double,
    azimuth: Float,
    showIcon: Boolean,
    mapTrigger: Int,
    measurements: List<Measurement>,
    lineColors: List<Color>
) {
    val context = LocalContext.current
    val mapState = remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(mapTrigger) {
        mapState.value?.controller?.animateTo(GeoPoint(latitude, longitude))
    }

    /*val mapPosition = remember(latitude, longitude) {
        // Map changes center with latitude and longitude
        GeoPoint(latitude, longitude)
    }*/

    /*remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }*/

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
        modifier = Modifier.fillMaxSize(), // Fullscreen
        update = { mapView ->
            mapView.overlays.removeIf { it is Polyline }

            measurements.forEachIndexed { index, measurement ->
                val start = GeoPoint(measurement.lat, measurement.lon)
                val end = calculateEndPoint(start, measurement.azimuth.toDouble(), 10.0)

                val composeColor = lineColors[index % lineColors.size]

                val androidColor = android.graphics.Color.argb(
                    (composeColor.alpha * 255).toInt(),
                    (composeColor.red * 255).toInt(),
                    (composeColor.green * 255).toInt(),
                    (composeColor.blue * 255).toInt()
                )

                val frozenLine = Polyline(mapView).apply {
                    setPoints(listOf(start, end))
                    outlinePaint.color = androidColor
                    outlinePaint.strokeWidth = 4f
                }
                mapView.overlays.add(frozenLine)
            }

            if (showIcon) {
                val currentPoint = GeoPoint(latitude, longitude)

                val dynamicEnd = calculateEndPoint(currentPoint, azimuth.toDouble(), 10.0)
                val dynamicLine = Polyline(mapView).apply {
                    setPoints(listOf(currentPoint, dynamicEnd))
                    outlinePaint.color = android.graphics.Color.RED
                    outlinePaint.strokeWidth = 6f
                }
                mapView.overlays.add(dynamicLine)

                // Update marker
                val marker = mapView.overlays.filterIsInstance<Marker>().firstOrNull() ?: Marker(mapView).also {
                    mapView.overlays.add(it)
                }

                mapView.overlays.remove(marker)
                mapView.overlays.add(marker)

                marker.position = currentPoint
                marker.rotation = -azimuth

                // Icon logic
                val currentPositionIcon = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.baseline_arrow_circle_up_24)
                if (currentPositionIcon != null) {
                    val size = 120
                    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    currentPositionIcon.setBounds(0, 0, canvas.width, canvas.height)
                    currentPositionIcon.draw(canvas)
                    marker.icon = android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
                }

                // Define anchor so the marker does not float when zooming the map
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

            } else {
                // If the signal is not fixed, removes every marker
                mapView.overlays.clear()
            }
            // Force visual update
            mapView.invalidate()
        }
    )
}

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