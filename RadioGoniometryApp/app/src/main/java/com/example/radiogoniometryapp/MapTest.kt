package com.example.radiogoniometryapp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@Composable
fun MapTest(latitude: Double, longitude: Double) {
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
                controller.setZoom(18.0)

                // Starting point: Lisboa
                /*val startPoint = GeoPoint(38.7223, -9.1393)
                controller.setZoom(15.0)
                controller.setCenter(startPoint)*/
            }
        },
        modifier = Modifier.fillMaxSize(), // Fullscreen
        update = { mapView ->
            // Map changes center with latitude and longitude
            val currentPoint = GeoPoint(latitude, longitude)
            mapView.controller.animateTo(currentPoint)
        }
    )
}