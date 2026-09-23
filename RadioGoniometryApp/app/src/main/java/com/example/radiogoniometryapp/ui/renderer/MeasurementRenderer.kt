package com.example.radiogoniometryapp.ui.renderer

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.ui.map.CircleMarkerCache
import com.example.radiogoniometryapp.ui.map.LobColor
import com.example.radiogoniometryapp.ui.map.MeasurementOverlay
import com.example.radiogoniometryapp.ui.map.MeasurementOverlayCache
import com.example.radiogoniometryapp.ui.map.calculateEndPoint
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

object MeasurementRenderer {
    fun render(
        mapView: MapView,
        context: Context,
        measurements: List<Measurement>,
        selectedMeasurement: Measurement?,
        onMeasurementSelected: (Measurement?) -> Unit
    ) {
        // ===== [ TAP-TO-DESELECT OVERLAY ] ============================================================================
        // Ensures a MapEventsOverlay is present at index 0 to handle taps on empty map areas
        if (mapView.overlays.none { it is MapEventsOverlay }) {
            mapView.overlays.add(
                0, MapEventsOverlay(
                object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?) =
                        true.also { onMeasurementSelected(null) }

                    override fun longPressHelper(p: GeoPoint?) = false
                }
            ))
        }

        // ===== [ CAHCE DIFF ] =========================================================================================
        // Tracks which existing overlays are no longer in the current measurements list
        val existingIds = MeasurementOverlayCache.overlays.keys.toMutableSet()

        measurements.forEachIndexed { index, measurement ->
            existingIds.remove(measurement.timestamp)

            val androidColor = LobColor.forIndexAsArgb(measurement.colorIndex)
            val isSelected = measurement == selectedMeasurement

            // ===== [ CACHE HIT ] ======================================================================================
            // Overlay already exists — larger stroke width when selected
            MeasurementOverlayCache.overlays[measurement.timestamp]?.let { overlay ->
                overlay.line.outlinePaint.strokeWidth = if (isSelected) 18f else 8f

                return@forEachIndexed
            }

            // ===== [ CACHE MISS — CREATE NEW OVERLAY ] ================================================================
            val start = GeoPoint(measurement.lat, measurement.lon)
            val end = calculateEndPoint(start, measurement.azimuth.toDouble(), 50.0)

            // LOB line projected 50 km in the azimuth direction
            val line = Polyline(mapView).apply {
                setPoints(listOf(start, end))
                outlinePaint.color = androidColor
                outlinePaint.strokeWidth = if (isSelected) 18f else 8f
                setOnClickListener { _, _, _ ->
                    onMeasurementSelected(measurement)
                    true
                }
            }
            mapView.overlays.add(line)

            // Origin marker at the measurement position
            val marker = Marker(mapView).apply {
                position = start
                title = "LOB ${index + 1}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = CircleMarkerCache.get(
                    context = context,
                    color = androidColor,
                    size = if (isSelected) 60 else 42,
                    strokeColor = darken(androidColor)
                )
                setOnMarkerClickListener { _, _ ->
                    onMeasurementSelected(measurement)
                    true
                }
            }
            mapView.overlays.add(marker)

            MeasurementOverlayCache.overlays[measurement.timestamp] =
                MeasurementOverlay(line, marker, if (isSelected) 60 else 44)
        }

        // ===== [ REMOVE STALE OVERLAYS ] ==============================================================================
        // Removes overlays for measurements that are no longer in the list
        existingIds.forEach { id ->
            MeasurementOverlayCache.overlays[id]?.let {
                mapView.overlays.remove(it.line)
                mapView.overlays.remove(it.marker)
            }
            MeasurementOverlayCache.overlays.remove(id)
        }

        mapView.invalidate()
    }

    // ==================================================================================================================
    // HELPER
    // ==================================================================================================================

    private fun darken(color: Int): Int {
        val factor = 0.55f
        return android.graphics.Color.argb(
            255,
            (android.graphics.Color.red(color) * factor).toInt(),
            (android.graphics.Color.green(color) * factor).toInt(),
            (android.graphics.Color.blue(color) * factor).toInt()
        )
    }
}