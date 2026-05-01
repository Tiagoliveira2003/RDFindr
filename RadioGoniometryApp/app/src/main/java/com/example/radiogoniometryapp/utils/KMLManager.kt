package com.example.radiogoniometryapp.utils

import android.content.Context
import android.os.Environment
import com.example.radiogoniometryapp.model.Measurement
import com.example.radiogoniometryapp.ui.calculateEndPoint
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.*
import kotlin.text.Charsets.UTF_8

object KMLManager {

    fun exportKML(context: Context, jobName: String, measurements: List<Measurement>): String? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val fileName = "${jobName.replace(" ", "_")}_$timestamp.kml"
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        val file = File(directory, fileName)

        val kmlContent = StringBuilder()

        kmlContent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        kmlContent.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        kmlContent.append("<Document>\n")
        kmlContent.append("  <name>$jobName</name>\n")

        // Line style (blue)
        kmlContent.append("  <Style id=\"lobStyle\">\n")
        kmlContent.append("    <LineStyle>\n")
        kmlContent.append("      <color>ffff0000</color>\n") // Light Blue (AABBGGRR)
        kmlContent.append("      <width>3</width>\n")
        kmlContent.append("    </LineStyle>\n")
        kmlContent.append("  </Style>\n")

        // Target style (red icon)
        kmlContent.append("  <Style id=\"targetStyle\">\n")
        kmlContent.append("    <IconStyle>\n")
        kmlContent.append("      <scale>1.5</scale>\n")
        kmlContent.append("    </IconStyle>\n")
        kmlContent.append("  </Style>\n")

        measurements.forEachIndexed { index, m ->
            // Origin marker
            kmlContent.append("  <Placemark>\n")
            kmlContent.append("    <name>LOB ${index + 1} Origin</name>\n")
            kmlContent.append("    <Point><coordinates>${m.lon},${m.lat},0</coordinates></Point>\n")
            kmlContent.append("  </Placemark>\n")

            // Projected line
            val endPoint = calculateEndPoint(m.lat, m.lon, m.azimuth.toDouble(), 20.0)
            kmlContent.append("  <Placemark>\n")
            kmlContent.append("    <name>LOB ${index + 1} Line</name>\n")
            kmlContent.append("    <styleUrl>#lobStyle</styleUrl>\n")
            kmlContent.append("    <LineString>\n")
            kmlContent.append("      <coordinates>${m.lon},${m.lat},0 ${endPoint.second},${endPoint.first},0</coordinates>\n")
            kmlContent.append("    </LineString>\n")
            kmlContent.append("  </Placemark>\n")
        }

        if (measurements.size >= 2) {
            val estimatedTarget = Triangulation.calculateIntersection(measurements)
            if (estimatedTarget != null) {
                kmlContent.append("  <Placemark>\n")
                kmlContent.append("    <name>ESTIMATED TARGET</name>\n")
                kmlContent.append("    <styleUrl>#targetStyle</styleUrl>\n")
                kmlContent.append("    <Point><coordinates>${estimatedTarget.second},${estimatedTarget.first},0</coordinates></Point>\n")
                kmlContent.append("  </Placemark>\n")
            }
        }

        kmlContent.append("</Document>\n")
        kmlContent.append("</kml>")

        return try {
            FileOutputStream(file).use { it.write(kmlContent.toString().toByteArray(UTF_8)) }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun calculateEndPoint(lat: Double, lon: Double, azimuth: Double, distKm: Double): Pair<Double, Double> {
        val R = 6371.0 // Earth radius
        val brng = Math.toRadians(azimuth)
        val dR = distKm / R
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = asin(sin(lat1) * cos(dR) + cos(lat1) * sin(dR) * cos(brng))
        val lon2 = lon1 + atan2(sin(brng) * sin(dR) * cos(lat1), cos(dR) - sin(lat1) * sin(lat2))
        return Pair(Math.toDegrees(lat2), Math.toDegrees(lon2))
    }
}