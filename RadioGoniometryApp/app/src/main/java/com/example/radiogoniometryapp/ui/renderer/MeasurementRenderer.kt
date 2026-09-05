package com.example.radiogoniometryapp.ui.renderer

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.ui.map.CircleMarkerCache
import com.example.radiogoniometryapp.ui.map.LineMarkerCache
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
        if (mapView.overlays.none { it is MapEventsOverlay }) {
            mapView.overlays.add(0, MapEventsOverlay(
                object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?) = true.also { onMeasurementSelected(null) }
                    override fun longPressHelper(p: GeoPoint?) = false
                }
            ))
        }

        val existingIds = MeasurementOverlayCache.overlays.keys.toMutableSet()

        measurements.forEachIndexed { index, measurement ->
            existingIds.remove(measurement.timestamp)

            val androidColor = LobColor.forIndexAsArgb(measurement.colorIndex)

            val isSelected = measurement == selectedMeasurement

            MeasurementOverlayCache.overlays[measurement.timestamp]?.let { overlay ->
                overlay.line.outlinePaint.strokeWidth = if (isSelected) 18f else 8f

                return@forEachIndexed
            }

            val start = GeoPoint(measurement.lat, measurement.lon)

            val end = calculateEndPoint(start, measurement.azimuth.toDouble(), 50.0)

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
                MeasurementOverlay(
                    line,
                    marker,
                    if (isSelected) 60 else 44
                )
        }

        existingIds.forEach { id ->
            MeasurementOverlayCache.overlays[id]?.let {
                mapView.overlays.remove(it.line)
                mapView.overlays.remove(it.marker)
            }

            MeasurementOverlayCache.overlays.remove(id)
        }

        mapView.invalidate()
    }

    private fun Color.toAndroidColor(): Int =
        android.graphics.Color.argb(
            (alpha * 255).toInt(),
            (red * 255).toInt(),
            (green * 255).toInt(),
            (blue * 255).toInt()
        )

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