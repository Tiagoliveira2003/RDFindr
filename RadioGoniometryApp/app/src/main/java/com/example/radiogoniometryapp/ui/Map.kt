package com.example.radiogoniometryapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
fun Map(latitude: Double, longitude: Double, azimuth: Float) {
    val context = LocalContext.current

    remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    // AndroidView allows MapView integration in Compose
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                // Defines map images source (Mapnik is the standard)
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true) // Zoom with two fingers
                controller.setZoom(19.0)
            }
        },
        modifier = Modifier.fillMaxSize(), // Fullscreen
        update = { mapView ->
            // Map changes center with latitude and longitude
            val currentPoint = GeoPoint(latitude, longitude)
            mapView.controller.animateTo(currentPoint)

            // Remove other markers
            mapView.overlays.clear()

            // Create marker at current position
            val marker = Marker(mapView)
            marker.position = currentPoint

            val currentPositionIcon = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.img)

            if (currentPositionIcon != null) {
                val size = 100

                val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                currentPositionIcon.setBounds(0, 0, canvas.width, canvas.height)
                currentPositionIcon.draw(canvas)

                marker.icon = android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
            }

            marker.rotation = -azimuth

            // Define anchor so the marker does not float when zooming the map
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

            marker.title = "My Position"

            mapView.overlays.add(marker)

            // Force visual update
            mapView.invalidate()
        }
    )
}