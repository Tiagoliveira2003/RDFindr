package com.example.radiogoniometryapp.utils

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import com.example.radiogoniometryapp.model.Measurement
import org.osmdroid.util.GeoPoint
import kotlin.math.*

object Triangulation {
    fun calculateIntersection(measurements: List<Measurement>): Pair<Double, Double>? {
        if (measurements.size < 2) return null

        // ===== [ DATA PREPARATION ] =========================================================================================================
        val p1 = measurements[0]
        val p2 = measurements[1]

        val lat1 = Math.toRadians(p1.lat)
        val lon1 = Math.toRadians(p1.lon)
        val brng13 = Math.toRadians(p1.azimuth.toDouble())

        val lat2 = Math.toRadians(p2.lat)
        val lon2 = Math.toRadians(p2.lon)
        val brng23 = Math.toRadians(p2.azimuth.toDouble())

        // ===== [ BASE LINE CALCULATION (P1 -> P2) ] =========================================================================================
        val dLat = lat2 - lat1
        val dLon = lon2 - lon1

        // Angular distance between the two measurement points
        val dist12 = 2 * asin(sqrt(sin(dLat/2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon/2).pow(2)))
        if (dist12 == 0.0) return null

        // Initial azimuths between points P1 and P2 (brng12 and brng21)
        val brngA = acos((sin(lat2) - sin(lat1) * cos(dist12)) / (sin(dist12) * cos(lat1)))
        val brngB = acos((sin(lat1) - sin(lat2) * cos(dist12)) / (sin(dist12) * cos(lat2)))

        val brng12 = if (sin(lon2 - lon1) > 0) brngA else 2 * PI - brngA
        val brng21 = if (sin(lon2 - lon1) > 0) 2 * PI - brngB else brngB

        // ===== [ TRIANGLE INTERNAL ANGLES CALCULATION ] =====================================================================================
        // Angle between lines P1-P2 and P1-target
        val alpha1 = (brng13 - brng12 + PI) % (2 * PI) - PI
        // Angle between lines P2-P1 and P2-target
        val alpha2 = (brng21 - brng23 + PI) % (2 * PI) - PI

        // Geometrical validations
        if (sin(alpha1) == 0.0 && sin(alpha2) == 0.0) return null   // Parallel lines: infinite solutions
        //if (sin(alpha1) * sin(alpha2) < 0) return null              // Lines are divergent: ambiguous solution

        // Angle at the apex (vértice) of the target (P3)
        val alpha3 = acos(-cos(alpha1) * cos(alpha2) + sin(alpha1) * sin(alpha2) * cos(dist12))
        if (abs(sin(alpha1)) < 0.01 || abs(sin(alpha2)) < 0.01) return null
        // Angular distance from P1 towards intersection point
        val dist13 = atan2(sin(dist12) * sin(alpha1) * sin(alpha2), cos(alpha2) + cos(alpha1) * cos(alpha3))

        // ===== [ DETERMINATION OF THE COORDINATES OF THE INTERSECTION POINT ] ===============================================================
        val lat3 = asin(sin(lat1) * cos(dist13) + cos(lat1) * sin(dist13) * cos(brng13))
        val dLon13 = atan2(sin(brng13) * sin(dist13) * cos(lat1), cos(dist13) - sin(lat1) * sin(lat3))
        val lon3 = lon1 + dLon13

        val distanceKm = dist13 * 6371.0

        if (distanceKm > 20.0) return null

        return Pair(Math.toDegrees(lat3), Math.toDegrees(lon3))
    }

    fun calculateAllIntersections(measurements: List<Measurement>): List<GeoPoint> {
        val intersections = mutableListOf<GeoPoint>()

        if (measurements.size < 3)
            return intersections

        // Find all possible intersections
        for (i in measurements.indices) {
            for (j in i + 1 until measurements.size) {
                val point = calculateIntersection(listOf(measurements[i], measurements[j]))
                point?.let {
                    intersections.add(GeoPoint(it.first, it.second))
                }
            }
        }

        /*if (points.size > 3) {
            return convexHull(points)
        }*/

        Log.d("TRIANGULATION", "Found ${intersections.size} intersections")

        intersections.forEachIndexed { index, point ->
            Log.d(
                "TRIANGULATION",
                "Intersection $index -> ${point.latitude}, ${point.longitude}"
            )
        }

        return sortPolygon(intersections)
    }

    /*private fun cross(o: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        return (a.longitude - o.longitude) * (b.latitude - o.latitude) -
                (a.latitude - o.latitude) * (b.longitude - o.longitude)
    }*/

    /*private fun convexHull(points: List<GeoPoint>): List<GeoPoint> {
        if (points.size <= 3) return points

        val sorted = points.sortedWith(
            compareBy<GeoPoint> { it.longitude }
                .thenBy { it.latitude}
        )

        val lower = mutableListOf<GeoPoint>()

        for (p in sorted) {
            while (
                lower.size >= 2 &&
                cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0
            ) {
                lower.removeAt(lower.size - 1)
            }
            lower.add(p)
        }

        val upper = mutableListOf<GeoPoint>()

        for (p in sorted.reversed()) {
            while (
                upper.size >= 2 &&
                cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0
            ) {
                upper.removeAt(upper.size - 1)
            }
            upper.add(p)
        }
        lower.removeAt(lower.size - 1)
        upper.removeAt(upper.size - 1)

        return lower + upper
    }*/

    private fun sortPolygon(points: List<GeoPoint>): List<GeoPoint> {
        if (points.size < 3)
            return points

        val centerLat = points.map { it.latitude }.average()

        val centerLon = points.map { it.longitude }.average()

        return points.sortedBy {
            atan2(it.latitude - centerLat, it.longitude - centerLon)
        }
    }
}