package com.example.radiogoniometryapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.radiogoniometryapp.R
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun Map(latitude: Double, longitude: Double, azimuth: Float, showIcon: Boolean, mapTrigger: Int) {
    val context = LocalContext.current

    val mapState = remember { mutableStateOf<MapView?>(null) }

    LaunchedEffect(latitude, longitude, mapTrigger) {
        mapState.value?.let { mapView ->
            mapView.controller.animateTo(GeoPoint(latitude, longitude))
        }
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
            if (showIcon) {
                val currentPoint = GeoPoint(latitude, longitude)

                val marker = mapView.overlays.filterIsInstance<Marker>().firstOrNull() ?: Marker(mapView).also {
                    mapView.overlays.add(it)
                }

                // Remove other markers
                /*mapView.overlays.clear()

                // Create marker at current position
                val marker = Marker(mapView)
                marker.position = currentPoint*/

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