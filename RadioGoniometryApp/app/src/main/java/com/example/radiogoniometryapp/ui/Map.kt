package com.example.radiogoniometryapp.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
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
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.ui.renderer.MeasurementRenderer
import com.example.radiogoniometryapp.ui.renderer.TriangulationRenderer
import com.example.radiogoniometryapp.utils.Triangulation
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon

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
    modifier: Modifier = Modifier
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
        modifier = modifier.fillMaxSize(),
        /*update = { mapView ->

            mapView.overlays.removeAll(measurementOverlays.toSet())
            measurementOverlays.clear()

            mapView.invalidate()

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
                val composeColor = lineColors[measurement.colorIndex]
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

            val result = Triangulation.calculateAllIntersections(measurements)

            val weightedIntersections = result.intersections
            val estimatedCenter = result.estimatedCenter
            val confidence = result.confidence

            if (estimatedCenter != null) {
                onEstimatedTargetChanged(
                    EstimatedTarget(
                        position = estimatedCenter,
                        confidence = confidence
                    )
                )
            } else {
                onEstimatedTargetChanged(estimatedCenter)
            }

            /*intersectionPoints.forEachIndexed { index, point ->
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
            }*/

            weightedIntersections.forEachIndexed { index, intersection ->
                val point = intersection.point
                val weight = intersection.weight

                val intersectionMarker = Marker(mapView).apply {
                    position = point
                    title = "Intersection ${index + 1}"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    val size = (24 + weight * 20).toInt()

                    val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)

                    val alpha = (80 + intersection.weight * 175).toInt()

                    val fillPaint = Paint().apply {
                        color = android.graphics.Color.argb(alpha, 60, 60, 60)
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }

                    val strokePaint = Paint().apply {
                        color = android.graphics.Color.BLACK
                        style = Paint.Style.STROKE
                        strokeWidth = 3f
                        isAntiAlias = true
                    }

                    val radius = (size / 2f) - strokePaint.strokeWidth

                    canvas.drawCircle(size / 2f, size / 2f, radius, fillPaint)
                    canvas.drawCircle(size / 2f, size / 2f, radius, strokePaint)

                    icon = bitmap.toDrawable(context.resources)
                }

                mapView.overlays.add(intersectionMarker)
            }

            val polygonPoints = weightedIntersections.map { it.point }

            if (polygonPoints.size >= 3) {
                val probableArea = Polygon().apply {
                    points = polygonPoints

                    fillPaint.color = android.graphics.Color.argb(40, 0, 191, 255)

                    outlinePaint.color = android.graphics.Color.argb(140, 0, 150, 255)
                    outlinePaint.strokeWidth = 4f
                }

                mapView.overlays.add(probableArea)
            }

            estimatedCenter?.let { center ->
                val centerMarker = Marker(mapView).apply {
                    position = center
                    title = "Estimated Target Position"
                    subDescription =
                        "Lat: %.5f, Lon: %.5f".format(center.latitude, center.longitude)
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
        }*/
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

        /*val lineMarker = ContextCompat.getDrawable(context, R.drawable.line_marker)

        val existingIds = MeasurementOverlayCache.overlays.keys.toMutableSet()

        // Render measurements (fixed LOBs)
        measurements.forEachIndexed { index, measurement ->
            existingIds.remove(measurement.timestamp)

            val composeColor = lineColors[measurement.colorIndex]
            val androidColor = composeColor.toAndroidColor()

            val isSelected = measurement == selectedMeasurement

            MeasurementOverlayCache.overlays[measurement.timestamp]?.let { overlay ->
                overlay.line.outlinePaint.strokeWidth = if (isSelected) 18f else 8f

                return@forEachIndexed
            }

            val start = GeoPoint(measurement.lat, measurement.lon)
            val end = calculateEndPoint(start, measurement.azimuth.toDouble(), 50.0)

            // Draw line (LOB)
            val line = Polyline(mv).apply {
                setPoints(listOf(start, end))
                outlinePaint.color = androidColor
                outlinePaint.strokeWidth = if (isSelected) 18f else 8f

                setOnClickListener { _, _, _ ->
                    onMeasurementSelected(measurement)
                    true
                }
            }

            mv.overlays.add(line)

            val size = if (isSelected) 70 else 50

            val marker = Marker(mv).apply {
                position = start
                title = "LOB ${index + 1}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = LineMarkerCache.get(context, androidColor, size)

                // Allows to select LOB by clicking on the origin marker
                setOnMarkerClickListener { _, _ ->
                    onMeasurementSelected(measurement)
                    true
                }
            }

            mv.overlays.add(marker)

            MeasurementOverlayCache.overlays[measurement.timestamp] = MeasurementOverlay(line, marker, size)

            // Color conversion (Compose -> Android)
            /*val androidColor = android.graphics.Color.argb(
                (composeColor.alpha * 255).toInt(),
                (composeColor.red * 255).toInt(),
                (composeColor.green * 255).toInt(),
                (composeColor.blue * 255).toInt()
            )*/



            // Draw marker at origin
            //if (lineMarker != null) {}

        }

        existingIds.forEach { id ->
            MeasurementOverlayCache.overlays[id]?.let { overlay ->
                mv.overlays.remove(overlay.line)
                mv.overlays.remove(overlay.marker)
            }

            MeasurementOverlayCache.overlays.remove(id)
        }

        val result = Triangulation.calculateAllIntersections(measurements)
        val estimatedCenter = result.estimatedCenter

        if (estimatedCenter != null) {
            onEstimatedTargetChanged(EstimatedTarget(estimatedCenter, result.confidence))
        } else {
            onEstimatedTargetChanged(null)
        }

        /*intersectionPoints.forEachIndexed { index, point ->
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
        }*/

        result.intersections.forEachIndexed { index, intersection ->
            val point = intersection.point
            val weight = intersection.weight
            val size = (24 + weight * 20).toInt()
            val alpha = (80 + intersection.weight * 175).toInt()
            val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val fillPaint = Paint().apply {
                color = android.graphics.Color.argb(alpha, 60, 60, 60)
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val strokePaint = Paint().apply {
                color = android.graphics.Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 3f
                isAntiAlias = true
            }
            val radius = (size / 2f) - strokePaint.strokeWidth
            canvas.drawCircle(size / 2f, size / 2f, radius, fillPaint)
            canvas.drawCircle(size / 2f, size / 2f, radius, strokePaint)

            val marker = Marker(mv).apply {
                position = point
                title = "Intersection ${index + 1}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = bitmap.toDrawable(context.resources)
                setTag(TAG_STATIC)
            }
            mv.overlays.add(marker)
        }

        val polygonPoints = result.intersections.map { it.point }
        if (polygonPoints.size >= 3) {
            val polygon = Polygon().apply {
                points = polygonPoints
                fillPaint.color = android.graphics.Color.argb(40, 0, 191, 255)
                outlinePaint.color = android.graphics.Color.argb(140, 0, 150, 255)
                outlinePaint.strokeWidth = 4f
                setTag(TAG_STATIC)
            }
            mv.overlays.add(polygon)
        }

        estimatedCenter?.let { center ->
            val size = 400 // Overall marker size
            val bitmap = createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val centerX = size / 2f
            val centerY = size / 2f

            canvas.drawCircle(centerX, centerY, size / 2f - 70f, Paint().apply {
                color = android.graphics.Color.argb(45, 0, 191, 255)
                style = Paint.Style.FILL
                isAntiAlias = true
            })
            canvas.drawCircle(centerX, centerY, size / 2f - 70f, Paint().apply {
                color = android.graphics.Color.argb(70, 0, 150, 255)
                style = Paint.Style.STROKE
                strokeWidth = 3f
                isAntiAlias = true
            })
            canvas.drawCircle(centerX, centerY, 28f, Paint().apply {
                color = android.graphics.Color.argb(70, 0, 120, 255)
                style = Paint.Style.FILL
                isAntiAlias = true
            })

            val centerMarker = Marker(mv).apply {
                position = center
                title = "Estimated Target Position"
                subDescription =
                    "Lat: %.5f, Lon: %.5f".format(center.latitude, center.longitude)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = bitmap.toDrawable(context.resources)
                setTag(TAG_STATIC)

                // Outer circle
                /*val outerRegionPaint = Paint().apply {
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
                canvas.drawCircle(centerX, centerY, coreRadius, centerCorePaint)*/

            }
            mv.overlays.add(centerMarker)
        }*/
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
        val lineStart = calculateEndPoint(currentPoint, azimuth.toDouble(), 0.0075)
        val lineEnd = calculateEndPoint(currentPoint, azimuth.toDouble(), 50.0)

        if (mapObjects.currentDirectionLine == null) {
            mapObjects.currentDirectionLine = Polyline(mv).apply {
                outlinePaint.color = directionColor
                outlinePaint.strokeWidth = 5f
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                setPoints(listOf(lineStart, lineEnd))
                isEnabled = false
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