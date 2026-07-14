package com.example.radiogoniometryapp.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.MapEventsOverlay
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
    selectedMeasurement: Measurement?,
    onMeasurementSelected: (Measurement?) -> Unit,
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
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER) // Remove zoom buttons
                controller.setZoom(19.0)
                controller.setCenter(GeoPoint(latitude, longitude))

                mapState.value = this
            }
        },
        modifier = modifier.fillMaxSize(),
        update = { mapView ->

            mapView.overlays.clear()

            val mapEventsReceiver = object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    onMeasurementSelected(null)
                    return true
                }
                override fun longPressHelper(p: GeoPoint?): Boolean = false
            }

            // Remove old lines and measurements
            //mapView.overlays.removeIf { it is Polyline || it is Marker || it is Polygon }

            mapView.overlays.add(MapEventsOverlay(mapEventsReceiver))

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

                val isCurrentSelected = (measurement == selectedMeasurement)

                // Draw line (LOB)
                val frozenLine = Polyline(mapView).apply {
                    setPoints(listOf(start, end))
                    outlinePaint.color = androidColor
                    outlinePaint.strokeWidth = if (isCurrentSelected) 18f else 8f

                    setOnClickListener { _, _, _ ->
                        onMeasurementSelected(measurement)
                        true
                    }
                }
                mapView.overlays.add(frozenLine)

                // Draw marker at origin
                if (lineMarker != null) {
                    val startMarker = Marker(mapView).apply {
                        position = start
                        title = "LOB ${index + 1}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                        val size = if (isCurrentSelected) 70 else 50

                        val bitmap = createBitmap(size, size)
                        val canvas = Canvas(bitmap)
                        lineMarker.setBounds(0, 0, canvas.width, canvas.height)
                        lineMarker.draw(canvas)
                        icon = bitmap.toDrawable(context.resources)
                        // Marker gets line color
                        icon.setTint(androidColor)

                        // Allows to select LOB by clicking on the origin marker
                        setOnMarkerClickListener { _, _ ->
                            onMeasurementSelected(measurement)
                            true
                        }
                    }
                    mapView.overlays.add(startMarker)
                }
            }

            val intersectionPoints = Triangulation.calculateAllIntersections(measurements)

            intersectionPoints.forEachIndexed { index, point ->
                val intersectionMarker = Marker(mapView).apply {
                    position = point
                    title = "Intersection ${index + 1}"
                    subDescription = "Lat: %.5f, Lon: %.5f".format(point.latitude, point.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    val size = 40
                    val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)

                    val fillPaint = Paint().apply {
                        color = android.graphics.Color.DKGRAY
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }

                    val strokePaint = Paint().apply {
                        color = android.graphics.Color.BLACK
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                        isAntiAlias = true
                    }

                    val radius = (size / 2f) - strokePaint.strokeWidth
                    val centerX = size / 2f
                    val centerY = size / 2f

                    canvas.drawCircle(centerX, centerY, radius, fillPaint)
                    canvas.drawCircle(centerX, centerY, radius, strokePaint)

                    icon = bitmap.toDrawable(context.resources)
                }
                mapView.overlays.add(intersectionMarker)
            }

            val geometricCenter = Triangulation.calculateGeometricCenter(intersectionPoints)

            geometricCenter?.let { centerPoint ->
                val centerMarker = Marker(mapView).apply {
                    position = centerPoint
                    title = "Geometric Center"
                    subDescription = "Lat: %.5f, Lon: %.5f".format(centerPoint.latitude, centerPoint.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    val size = 400 // Overall marker size

                    val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)

                    val centerX = size / 2f
                    val centerY = size / 2f

                    // Outer circle
                    val outerRegionPaint = Paint().apply {
                        color = android.graphics.Color.argb(45, 0, 191, 255)
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }

                    val outerStrokePaint = Paint().apply {
                        color = android.graphics.Color.argb(70, 0, 150, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        isAntiAlias = true
                    }

                    val outerRadius = (size / 2f) - 70f
                    canvas.drawCircle(centerX, centerY, outerRadius, outerRegionPaint)
                    canvas.drawCircle(centerX, centerY, outerRadius, outerStrokePaint)

                    // Internal/core circle
                    val centerCorePaint = Paint().apply {
                        color = android.graphics.Color.argb(70, 0, 120, 255)
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }

                    val coreRadius = 28f
                    canvas.drawCircle(centerX, centerY, coreRadius, centerCorePaint)

                    icon = bitmap.toDrawable(context.resources)
                }
                mapView.overlays.add(centerMarker)
            }

            val directionPaint = Color(0xFF60B8F3)
            val directionColor = directionPaint.toArgb()

            // Render current position (live LOB)
            if (showIcon) {
                val currentPoint = GeoPoint(latitude, longitude)
                val displayedAzimuth = azimuth.toDouble()
                val lineStart = calculateEndPoint(currentPoint, displayedAzimuth, 0.0075)
                val dynamicEnd = calculateEndPoint(currentPoint, displayedAzimuth, 50.0)

                // Draw live red line
                val dynamicLine = Polyline(mapView).apply {
                    setPoints(listOf(lineStart, dynamicEnd))
                    outlinePaint.color = directionColor
                    outlinePaint.strokeWidth = 5f
                    outlinePaint.isAntiAlias = true
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                mapView.overlays.add(dynamicLine)

                // Draw current position icon
                val arrowMarker = createCurrentPositionMarker(
                    mapView = mapView,
                    context = context,
                    position = currentPoint,
                    azimuth = azimuth,
                    directionColor = directionColor
                )

                mapView.overlays.add(arrowMarker)
            }

            // Force visual update
            mapView.invalidate()
        }
    )
}

private const val MARKER_SIZE_DP = 42
private const val ICON_SCALE = 1.08f
private const val CIRCLE_RADIUS_FACTOR = 0.38f

private fun createCurrentPositionMarker(
    mapView: MapView,
    context: Context,
    position: GeoPoint,
    azimuth: Float,
    directionColor: Int
): Marker {

    val currentPositionIcon = ContextCompat.getDrawable(context, R.drawable.position_icon)!!

    currentPositionIcon.setTint(android.graphics.Color.WHITE)

    return Marker(mapView).apply {

        this.position = position
        rotation = -azimuth

        val density = context.resources.displayMetrics.density

        val size = (MARKER_SIZE_DP * density).toInt()

        val iconSize = (size * ICON_SCALE).toInt()

        val shadowPadding = (8 * density).toInt()

        val bitmap = createBitmap(
            size + shadowPadding * 2,
            size + shadowPadding * 2
        )

        val canvas = Canvas(bitmap)

        val centerX = bitmap.width / 2f
        val centerY = bitmap.height / 2f

        setAnchor(
            centerX / bitmap.width.toFloat(),
            centerY / bitmap.height.toFloat()
        )

        // Shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = directionColor
            style = Paint.Style.FILL

            setShadowLayer(
                18f,
                0f,
                6f,
                android.graphics.Color.argb(100, 0, 0, 0)
            )
        }

        canvas.drawFilter = null

        canvas.drawCircle(
            centerX,
            centerY,
            size * CIRCLE_RADIUS_FACTOR,
            shadowPaint
        )

        // Blue circle
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = directionColor
            style = Paint.Style.FILL
        }

        canvas.drawCircle(
            centerX,
            centerY,
            size * CIRCLE_RADIUS_FACTOR,
            circlePaint
        )

        val left = (centerX - iconSize / 2f).toInt()
        val top  = (centerY - iconSize / 2f).toInt()

        // Icon
        currentPositionIcon.setBounds(
            left,
            top,
            left + iconSize,
            top + iconSize
        )

        currentPositionIcon.draw(canvas)

        icon = bitmap.toDrawable(context.resources)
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

    val lat2 = asin(sin(lat1) * cos(distanceInKm / radius) +
            cos(lat1) * sin(distanceInKm / radius) * cos(brng))

    val lon2 = lon1 + atan2(sin(brng) * sin(distanceInKm / radius) * cos(lat1),
            cos(distanceInKm / radius) - sin(lat1) * sin(lat2))

    return GeoPoint(Math.toDegrees(lat2), Math.toDegrees(lon2))
}