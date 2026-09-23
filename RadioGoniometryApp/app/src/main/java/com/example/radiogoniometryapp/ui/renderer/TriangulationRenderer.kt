package com.example.radiogoniometryapp.ui.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.example.radiogoniometryapp.model.EstimatedTarget
import com.example.radiogoniometryapp.ui.map.CircleMarkerCache
import com.example.radiogoniometryapp.ui.map.TriangulationOverlayCache
import com.example.radiogoniometryapp.utils.Triangulation
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.cos
import kotlin.math.sin


private object TriangulationTag // Used to identify triangulation overlays for bulk removal
object TriangulationRenderer {

    fun render(
        mapView: MapView,
        context: Context,
        result: Triangulation.IntersectionResult,
        onEstimatedTargetChanged: (EstimatedTarget?) -> Unit
    ) {
        // ===== [ CLEAR PREVIOUS OVERLAYS ] =========================================================================
        // Triangulation overlays are always fully rebuilt on each render call
        clear(mapView)

        // ===== [ ESTIMATED TARGET STATE ] ==========================================================================
        // Notifies the UI about the current estimated target position (or null if none)
        result.estimatedCenter?.let {
            onEstimatedTargetChanged(EstimatedTarget(position = it, confidence = result.confidence))
        } ?: onEstimatedTargetChanged(null)


        // ===== [ DRAW ] ============================================================================================
        drawIntersections(mapView, context, result.intersections)
        drawPolygon(mapView, result.intersections)
        result.estimatedCenter?.let { drawEstimatedTarget(mapView, context, it) }

        mapView.invalidate()
    }

    // ===============================================================================================================
    // DRAWING
    // ===============================================================================================================

    // Draws a weighted marker for each intersection point
    // Size and opacity scale with the intersection weight [0.0, 1.0]
    private fun drawIntersections(
        mapView: MapView,
        context: Context,
        intersections: List<Triangulation.WeightedIntersection>
    ) {
        intersections.forEachIndexed { index, intersection ->
            val baseSize = (22 + intersection.weight * 16).toInt()
            val size =
                if (baseSize % 2 != 0) baseSize + 1 else baseSize // Force even size for clear centering
            val fillAlpha = (80 + intersection.weight * 175).toInt()

            val marker = Marker(mapView).apply {
                position = intersection.point
                title = "Intersection ${index + 1}"
                icon = CircleMarkerCache.get(
                    context = context,
                    color = Color.rgb(60, 60, 60),
                    size = size,
                    alpha = fillAlpha,
                    strokeColor = Color.BLACK
                )
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                rotation = 0f
                infoWindow = null
                relatedObject = TriangulationTag
            }

            mapView.overlays.add(marker)
            TriangulationOverlayCache.overlays.add(marker)
        }
    }

    // Draws a convex polygon connecting all intersection points
    // Only drawn when there are 3 or more intersections
    private fun drawPolygon(
        mapView: MapView,
        intersections: List<Triangulation.WeightedIntersection>
    ) {
        val points = intersections.map { it.point }
        if (points.size < 3) return

        val polygon = Polygon().apply {
            this.points = points
            fillPaint.color = Color.argb(40, 0, 191, 255)
            outlinePaint.color = Color.argb(140, 0, 150, 255)
            outlinePaint.strokeWidth = 4f
            relatedObject = TriangulationTag
        }

        mapView.overlays.add(polygon)
        TriangulationOverlayCache.overlays.add(polygon)
    }

    // Draws the estimated target position as a confidence circle and a center marker
    private fun drawEstimatedTarget(
        mapView: MapView,
        context: Context,
        center: GeoPoint
    ) {
        // ===== [ CONFIDENCE CIRCLE ] ===============================================================================
        // Approximates a circle of fixed radius (in meters) as a polygon of geographic points
        val radiusMeters = 200.0

        val circlePoints = (0..360 step 6).map { angleDeg ->
            val rad = Math.toRadians(angleDeg.toDouble())
            val latOffset = (radiusMeters / 111320.0) * cos(rad)
            val lonOffset =
                (radiusMeters / (111320.0 * cos(Math.toRadians(center.latitude)))) * sin(rad)
            GeoPoint(center.latitude + latOffset, center.longitude + lonOffset)
        }

        val circle = Polygon().apply {
            points = circlePoints
            fillPaint.color = Color.argb(45, 0, 191, 255)
            outlinePaint.color = Color.argb(140, 0, 150, 255)
            outlinePaint.strokeWidth = 4f
            infoWindow = null
            relatedObject = TriangulationTag
        }
        mapView.overlays.add(circle)
        TriangulationOverlayCache.overlays.add(circle)

        // ===== [ CENTER MARKER ] ===================================================================================
        val marker = Marker(mapView).apply {
            position = center
            title = "Estimated Target Position"
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            rotation = 0f
            icon = CircleMarkerCache.get(
                context = context,
                color = Color.rgb(0, 120, 255),
                size = 44,
                alpha = 220,
                strokeColor = Color.rgb(0, 60, 180)
            )
            infoWindow = null
            relatedObject = TriangulationTag
        }
        mapView.overlays.add(marker)
        TriangulationOverlayCache.overlays.add(marker)
    }

    // ===============================================================================================================
    // CACHE MANAGEMENT
    // ===============================================================================================================

    // Removes all triangulation overlays from the map and clears the cache
    private fun clear(mapView: MapView) {
        TriangulationOverlayCache.overlays.forEach { mapView.overlays.remove(it) }
        TriangulationOverlayCache.overlays.clear()
    }
}