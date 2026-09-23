package com.example.radiogoniometryapp.ui.map

import android.content.Context
import android.graphics.Paint
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.radiogoniometryapp.model.Measurement
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.*
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.ui.renderer.MeasurementRenderer
import com.example.radiogoniometryapp.ui.renderer.TriangulationRenderer
import com.example.radiogoniometryapp.utils.Triangulation
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.CopyrightOverlay

private const val TAG_STATIC = "static"
private const val TAG_DYNAMIC = "dynamic"

@Composable
fun Map(
    latitude: Double,
    longitude: Double,
    azimuth: Float,
    showIcon: Boolean,
    mapTrigger: Int,
    measurements: List<Measurement>,
    selectedMeasurement: Measurement?,
    onMeasurementSelected: (Measurement?) -> Unit,
    onEstimatedTargetChanged: (EstimatedTarget?) -> Unit,
    modifier: Modifier = Modifier,
    navigationBarHeight: Int = 0
) {
    // ===== [ MAP CONTEXT & STATE ] ====================================================================================
    val context = LocalContext.current
    val mapState = remember { mutableStateOf<MapView?>(null) }

    val mapObjects = remember { MapObjects() }

    // ===== [ MAP ANIMATIONS / EFFECTS ] ===============================================================================
    // Responds to the "Center" button trigger
    LaunchedEffect(mapTrigger) {
        mapState.value?.controller?.animateTo(GeoPoint(latitude, longitude), 19.0, 1000L)
    }

    // ===== [ MAP RENDERER (OSMDROID) ] ================================================================================
    val mapView = remember { mutableStateOf<MapView?>(null) }

    // AndroidView allows MapView integration in Compose
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                // Defines map images source (Mapnik is the standard)
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true) // Zoom with two fingers
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER) // Remove zoom buttons
                controller.setZoom(19.0)
                controller.setCenter(GeoPoint(latitude, longitude))

                mapState.value = this
                mapView.value = this
            }
        },
        update = { mv ->
            mv.overlays.removeAll { it is CopyrightOverlay }

            mv.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    mv.viewTreeObserver.removeOnGlobalLayoutListener(this)

                    val insets = ViewCompat.getRootWindowInsets(mv)
                    val navBarHeight = insets
                        ?.getInsets(WindowInsetsCompat.Type.navigationBars())
                        ?.bottom ?: 0

                    val screenWidth = mv.context.resources.displayMetrics.widthPixels

                    mv.overlays.removeAll { it is CopyrightOverlay }

                    val copyright = CopyrightOverlay(mv.context)
                    copyright.setOffset(screenWidth / 2 + 35, navBarHeight + 25)
                    mv.overlays.add(0, copyright)
                    mv.invalidate()
                }
            })
        },
        modifier = modifier.fillMaxSize()
    )

    LaunchedEffect(measurements.toList(), selectedMeasurement) {
        val mv = mapView.value ?: return@LaunchedEffect

        MeasurementRenderer.render(
            mapView = mv,
            context = context,
            measurements = measurements,
            selectedMeasurement = selectedMeasurement,
            onMeasurementSelected = { onMeasurementSelected(it) }
        )

        TriangulationRenderer.render(
            mapView = mv,
            context = context,
            result = Triangulation.calculateAllIntersections(measurements),
            onEstimatedTargetChanged = onEstimatedTargetChanged
        )

        mapObjects.currentDirectionLine?.let { line ->
            mv.overlays.remove(line)
            mv.overlays.add(line)
        }
        mapObjects.currentPositionMarker?.let { marker ->
            mv.overlays.remove(marker)
            mv.overlays.add(marker)
        }

        mv.invalidate()
    }

    LaunchedEffect(latitude, longitude, azimuth, showIcon) {
        val mv = mapView.value ?: return@LaunchedEffect

        if (!showIcon) {
            mapObjects.clearDynamic(mv)
            mv.invalidate()
            return@LaunchedEffect
        }

        val directionColor = Color(0xFF60B8F3).toArgb()
        val currentPoint = GeoPoint(latitude, longitude)
        val lineStart = currentPoint
        val lineEnd = calculateEndPoint(currentPoint, azimuth.toDouble(), 50.0)

        if (mapObjects.currentDirectionLine == null) {
            mapObjects.currentDirectionLine = Polyline(mv).apply {
                outlinePaint.color = directionColor
                outlinePaint.strokeWidth = 5f
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                setPoints(listOf(lineStart, lineEnd))
            }
            mv.overlays.add(mapObjects.currentDirectionLine)
        } else {
            mapObjects.currentDirectionLine!!.setPoints(listOf(lineStart, lineEnd))
        }

        if (mapObjects.currentPositionMarker == null) {
            mapObjects.currentPositionMarker = createCurrentPositionMarker(
                mapView = mv,
                context = context,
                position = currentPoint,
                azimuth = azimuth,
                directionColor = directionColor
            )

            mv.overlays.add(mapObjects.currentPositionMarker)
        } else {
            mapObjects.currentPositionMarker!!.position = currentPoint
            mapObjects.currentPositionMarker!!.rotation = -azimuth
        }

        mapObjects.currentDirectionLine?.let { line ->
            mv.overlays.remove(line)
            mv.overlays.add(line)
        }
        mapObjects.currentPositionMarker?.let { marker ->
            mv.overlays.remove(marker)
            mv.overlays.add(marker)
        }

        mv.invalidate()
    }
}

private fun createCurrentPositionMarker(
    mapView: MapView,
    context: Context,
    position: GeoPoint,
    azimuth: Float,
    directionColor: Int
): Marker {
    return Marker(mapView).apply {
        this.position = position
        rotation = -azimuth

        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

        icon = CurrentPositionMarkerCache.get(context, directionColor)
    }
}

// ===== [ MATHEMATICAL UTILS ] =========================================================================================
// Calculates a destination point given a start point, an azimuth and a distance
// Haversine formula approach for geographic coordinates
fun calculateEndPoint(start: GeoPoint, azimuth: Double, distanceInKm: Double): GeoPoint {
    val radius = 6371.0 // Earth radius in km
    val lat1 = Math.toRadians(start.latitude)
    val lon1 = Math.toRadians(start.longitude)
    val brng = Math.toRadians(azimuth)

    val lat2 = asin(
        sin(lat1) * cos(distanceInKm / radius) +
                cos(lat1) * sin(distanceInKm / radius) * cos(brng)
    )

    val lon2 = lon1 + atan2(
        sin(brng) * sin(distanceInKm / radius) * cos(lat1),
        cos(distanceInKm / radius) - sin(lat1) * sin(lat2)
    )

    return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lon2))
}