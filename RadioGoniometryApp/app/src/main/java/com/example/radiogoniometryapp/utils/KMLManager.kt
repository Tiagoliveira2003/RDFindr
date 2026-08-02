package com.example.radiogoniometryapp.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.radiogoniometryapp.model.Measurement
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.*
import kotlin.text.Charsets.UTF_8
import androidx.core.graphics.createBitmap
import com.example.radiogoniometryapp.ui.LobColor

object KMLManager {
    fun exportKML(file: File, jobName: String, measurements: List<Measurement>): String? {
        val kmlText = buildKmlDocument(jobName, measurements)
        val usedColorIndices = measurements.map { it.colorIndex }.distinct()

        return try {
            ZipOutputStream(FileOutputStream(file)).use { zip ->
                zip.putNextEntry(ZipEntry("doc.kml"))
                zip.write(kmlText.toByteArray(UTF_8))
                zip.closeEntry()

                usedColorIndices.forEach { colorIndex ->
                    zip.putNextEntry(ZipEntry("icons/lob_$colorIndex.png"))
                    zip.write(renderLobIcon(LobColor.forIndexAsArgb(colorIndex)))
                    zip.closeEntry()
                }

                zip.putNextEntry(ZipEntry("icons/target.png"))
                zip.write(renderTargetIcon())
                zip.closeEntry()
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun buildKmlDocument(jobName: String, measurements: List<Measurement>): String {
        val kmlContent = StringBuilder()

        val result =
            if (measurements.size >= 2) Triangulation.calculateAllIntersections(measurements) else null
        val estimatedTarget = result?.estimatedCenter

        kmlContent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        kmlContent.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        kmlContent.append("<Document>\n")
        kmlContent.append("  <name>$jobName</name>\n")

        if (estimatedTarget != null) {
            val maxDistance = measurements.maxOfOrNull {
                haversineMeters(estimatedTarget.latitude, estimatedTarget.longitude, it.lat, it.lon)
            } ?: 1000.0

            val range = (maxDistance * 2.5).coerceIn(300.0, 20000.0)

            kmlContent.append("  <LookAt>\n")
            kmlContent.append("    <longitude>${estimatedTarget.longitude}</longitude>\n")
            kmlContent.append("    <latitude>${estimatedTarget.latitude}</latitude>\n")
            kmlContent.append("    <altitude>0</altitude>\n")
            kmlContent.append("    <heading>0</heading>\n")
            kmlContent.append("    <tilt>0</tilt>\n")
            kmlContent.append("    <range>$range</range>\n")
            kmlContent.append("  </LookAt>\n")
        }

        // Line style
        kmlContent.append("  <Style id=\"lobStyle\">\n")
        kmlContent.append("    <LineStyle>\n")
        kmlContent.append("      <color>ffff0000</color>\n") // Light Blue (AABBGGRR)
        kmlContent.append("      <width>3</width>\n")
        kmlContent.append("    </LineStyle>\n")
        kmlContent.append("  </Style>\n")

        val usedColorIndices = measurements.map { it.colorIndex }.distinct()
        usedColorIndices.forEach { colorIndex ->
            kmlContent.append("  <Style id=\"lobIconStyle$colorIndex\">\n")
            kmlContent.append("    <IconStyle>\n")
            kmlContent.append("      <scale>1.1</scale>\n")
            kmlContent.append("      <Icon><href>icons/lob_$colorIndex.png</href></Icon>\n")
            kmlContent.append("    </IconStyle>\n")
            kmlContent.append("  </Style>\n")
        }

        // Target style
        kmlContent.append("  <Style id=\"targetStyle\">\n")
        kmlContent.append("    <IconStyle>\n")
        kmlContent.append("      <scale>1.8</scale>\n")
        kmlContent.append("      <Icon><href>icons/target.png</href></Icon>\n")
        kmlContent.append("    </IconStyle>\n")
        kmlContent.append("  </Style>\n")

        measurements.forEachIndexed { index, m ->
            // Origin marker
            kmlContent.append("  <Placemark>\n")
            kmlContent.append("    <name>LOB ${index + 1} Origin</name>\n")
            kmlContent.append("    <styleUrl>#lobIconStyle${m.colorIndex}</styleUrl>\n")
            kmlContent.append(navigationLinks(m.lat, m.lon))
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

        if (estimatedTarget != null) {
            val confidenceStr =
                String.format(Locale.getDefault(), "%.1f", result.confidence).replace(".", ",")

            kmlContent.append("  <Placemark>\n")
            kmlContent.append("    <name>Estimated Target Position  (Conf: $confidenceStr%)</name>\n")
            kmlContent.append("    <styleUrl>#targetStyle</styleUrl>\n")
            kmlContent.append(
                navigationLinks(
                    estimatedTarget.latitude,
                    estimatedTarget.longitude
                )
            )
            kmlContent.append("    <Point><coordinates>${estimatedTarget.longitude},${estimatedTarget.latitude},0</coordinates></Point>\n")
            kmlContent.append("  </Placemark>\n")
        }

        kmlContent.append("</Document>\n")
        kmlContent.append("</kml>")

        return kmlContent.toString()
    }

    private fun navigationLinks(lat: Double, lon: Double): String {
        val gmaps = "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon"
        val waze = "https://waze.com/ul?ll=$lat,$lon&navigate=yes"

        return """
            <description><![CDATA[
                <!-- Import da Google Sans via Google Fonts -->
                <style>
                    @import url('https://fonts.googleapis.com/css2?family=Google+Sans:wght@500;700&display=swap');
                    
                    .nav-container {
                        font-family: 'Google Sans', 'Product Sans', Roboto, Arial, sans-serif;
                        padding: 2px;
                        width: 100%;
                        box-sizing: border-box;
                    }
                    .nav-title {
                        margin: 12px 0 8px 0;
                        font-size: 15px;
                        color: #202124;
                        font-weight: 500;
                        letter-spacing: 0.1px;
                    }
                </style>
    
                <div class="nav-container">
                    <p class="nav-title">Iniciar navegação</p>
                    
                    <table style="width: 100%; border-collapse: collapse; border: none;">
                        <tr>
                            <!-- Botão Google Maps -->
                            <td style="width: 50%; padding-right: 3px; border: none;">
                                <a href="$gmaps" style="
                                    display: block;
                                    background-color: #1a73e8;
                                    color: #ffffff;
                                    text-align: center;
                                    padding: 10px 10px;
                                    border-radius: 6px;
                                    text-decoration: none;
                                    font-weight: bold;
                                    font-size: 13px;
                                    white-space: nowrap;
                                ">
                                    Google Maps &#8599;
                                </a>
                            </td>
                            
                            <!-- Botão Waze -->
                            <td style="width: 50%; padding-left: 3px; border: none;">
                                <a href="$waze" style="
                                    display: block;
                                    background-color: #33ccff;
                                    color: #000000;
                                    text-align: center;
                                    padding: 10px 10px;
                                    border-radius: 6px;
                                    text-decoration: none;
                                    font-weight: bold;
                                    font-size: 13px;
                                    white-space: nowrap;
                                ">
                                    Waze &#8599;
                                </a>
                            </td>
                        </tr>
                    </table>    
                </div>
            ]]></description>
        """.trimIndent() + "\n"
    }

    private fun renderLobIcon(colorArgb: Int, size: Int = 10): ByteArray {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val centerX = size / 2f
        val centerY = size / 2f

        val fillPaint = Paint().apply {
            color = colorArgb
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val strokePaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        val radius = (size / 2f) - strokePaint.strokeWidth
        canvas.drawCircle(centerX, centerY, radius, fillPaint)
        canvas.drawCircle(centerX, centerY, radius, strokePaint)

        return bitmap.toPng()
    }

    private fun renderTargetIcon(size: Int = 140): ByteArray {
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val centerX = size / 2f
        val centerY = size / 2f

        val outerFill = Paint().apply {
            color = Color.argb(90, 0, 150, 255)
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val outerStroke = Paint().apply {
            color = Color.argb(160, 0, 120, 255)
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
        }

        val outerRadius = size / 2f - 2f
        canvas.drawCircle(centerX, centerY, outerRadius, outerFill)
        canvas.drawCircle(centerX, centerY, outerRadius, outerStroke)

        val coreFill = Paint().apply {
            color = Color.argb(220, 0, 120, 255)
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        canvas.drawCircle(centerX, centerY, size / 4f, coreFill)

        return bitmap.toPng()
    }

    private fun Bitmap.toPng(): ByteArray {
        val stream = ByteArrayOutputStream()

        compress(Bitmap.CompressFormat.PNG, 100, stream)

        return stream.toByteArray()
    }

    private fun calculateEndPoint(
        lat: Double,
        lon: Double,
        azimuth: Double,
        distKm: Double
    ): Pair<Double, Double> {
        val R = 6371.0 // Earth radius
        val brng = Math.toRadians(azimuth)
        val dR = distKm / R
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = asin(sin(lat1) * cos(dR) + cos(lat1) * sin(dR) * cos(brng))
        val lon2 = lon1 + atan2(sin(brng) * sin(dR) * cos(lat1), cos(dR) - sin(lat1) * sin(lat2))

        return Pair(Math.toDegrees(lat2), Math.toDegrees(lon2))
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) *
                cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)

        return R * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}