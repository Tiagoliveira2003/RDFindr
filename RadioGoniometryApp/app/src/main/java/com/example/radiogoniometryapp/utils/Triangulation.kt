package com.example.radiogoniometryapp.utils

import android.util.Log
import com.example.radiogoniometryapp.model.Measurement
import org.osmdroid.util.GeoPoint
import kotlin.math.*

object Triangulation {
    data class WeightedIntersection(
        val point: GeoPoint,
        val weight: Double,
        val label: String = "",
        val timestamp: Long = 0L
    )

    data class IntersectionResult(
        val intersections: List<WeightedIntersection>,
        val estimatedCenter: GeoPoint?,
        val confidence: Double
    )

    private data class LabeledPoint(val point: GeoPoint, val label: String, val timestamp: Long)

    private const val CONFIDENCE_DISTANCE_MIN_M = 100.0
    private const val CONFIDENCE_DISTANCE_MAX_M = 1000.0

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
        val dist12 =
            2 * asin(sqrt(sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)))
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
        //if (sin(alpha1) == 0.0 && sin(alpha2) == 0.0) return null   // Parallel lines: infinite solutions
        if (abs(sin(alpha1)) < 0.005 || abs(sin(alpha2)) < 0.005) return null
        if (sin(alpha1) * sin(alpha2) < 0) return null              // Lines are divergent: ambiguous solution

        // Angle at the apex (vértice) of the target (P3)
        val alpha3 = acos(-cos(alpha1) * cos(alpha2) + sin(alpha1) * sin(alpha2) * cos(dist12))
        // Angular distance from P1 towards intersection point
        val dist13 =
            atan2(sin(dist12) * sin(alpha1) * sin(alpha2), cos(alpha2) + cos(alpha1) * cos(alpha3))

        // ===== [ DETERMINATION OF THE COORDINATES OF THE INTERSECTION POINT ] ===============================================================
        val lat3 = asin(sin(lat1) * cos(dist13) + cos(lat1) * sin(dist13) * cos(brng13))
        val dLon13 =
            atan2(sin(brng13) * sin(dist13) * cos(lat1), cos(dist13) - sin(lat1) * sin(lat3))
        val lon3 = lon1 + dLon13
        if (dist13 < 0.0) return null

        val distanceKm = dist13 * 6371.0

        if (distanceKm > 20.0) return null

        return Pair(Math.toDegrees(lat3), Math.toDegrees(lon3))
    }

    fun calculateAllIntersections(measurements: List<Measurement>): IntersectionResult {
        if (measurements.size < 2)
            return IntersectionResult(
                intersections = emptyList(),
                estimatedCenter = null,
                confidence = 0.0
            )

        val intersections = mutableListOf<LabeledPoint>()

        // Find all possible intersections
        for (i in measurements.indices) {
            for (j in i + 1 until measurements.size) {
                val point = calculateIntersection(listOf(measurements[i], measurements[j]))
                point?.let {
                    intersections.add(
                        LabeledPoint(
                            point = GeoPoint(it.first, it.second),
                            label = "LOB ${i + 1} x LOB ${j + 1}",
                            timestamp = max(measurements[i].timestamp, measurements[j].timestamp)
                        )
                    )
                }
            }
        }

        Log.d("TRIANGULATION", "Found ${intersections.size} intersections")

        val cluster = findMainCluster(intersections)
        val weighted = calculateWeights(cluster)
        val estimatedCenter = calculateWeightedCenter(weighted)

        val confidence =
            if (estimatedCenter != null) {
                calculateConfidence(estimatedCenter, weighted)
            } else {
                0.0
            }

        return IntersectionResult(
            intersections = weighted,
            estimatedCenter = estimatedCenter,
            confidence = confidence
        )
    }

    fun calculateWeightedCenter(points: List<WeightedIntersection>): GeoPoint? {
        if (points.isEmpty()) return null

        val totalWeight = points.sumOf { it.weight }

        if (totalWeight == 0.0) return null

        val latitude = points.sumOf { it.point.latitude * it.weight } / totalWeight

        val longitude = points.sumOf { it.point.longitude * it.weight } / totalWeight

        return GeoPoint(latitude, longitude)
    }

    private fun findMainCluster(points: List<LabeledPoint>): List<LabeledPoint> {
        if (points.size <= 2) return points

        val nearestDistances = mutableListOf<Double>()

        for (i in points.indices) {
            var nearest = Double.MAX_VALUE

            for (j in points.indices) {
                if (i == j) continue

                val d = haversineDistance(
                    points[i].point.latitude,
                    points[i].point.longitude,
                    points[j].point.latitude,
                    points[j].point.longitude
                )

                if (d < nearest) nearest = d
            }

            if (nearest != Double.MAX_VALUE) nearestDistances += nearest
        }

        val medianDistance = max(median(nearestDistances), 1.0)
        val nodes = points.map { GraphNode(it) }

        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val d = haversineDistance(
                    nodes[i].point.point.latitude,
                    nodes[i].point.point.longitude,
                    nodes[j].point.point.latitude,
                    nodes[j].point.point.longitude
                )

                if (d <= medianDistance * 1.5) {
                    nodes[i].neighbours += nodes[j]
                    nodes[j].neighbours += nodes[i]
                }
            }
        }

        val visited = mutableSetOf<GraphNode>()
        var bestCluster = emptyList<LabeledPoint>()

        for (node in nodes) {
            if (node in visited) continue

            val component = mutableListOf<LabeledPoint>()
            val stack = ArrayDeque<GraphNode>()
            stack += node

            while (stack.isNotEmpty()) {
                val current = stack.removeLast()

                if (!visited.add(current)) continue

                component += current.point

                current.neighbours.forEach { if (it !in visited) stack += it }
            }

            if (component.size > bestCluster.size) bestCluster = component
        }

        return bestCluster
    }

    private fun calculateWeights(points: List<LabeledPoint>): List<WeightedIntersection> {
        if (points.size <= 2) {
            return points.map { WeightedIntersection(it.point, 1.0, it.label, it.timestamp) }
        }

        val nearestDistances = mutableListOf<Double>()

        for (i in points.indices) {
            var nearest = Double.MAX_VALUE

            for (j in points.indices) {
                if (i == j) continue

                val d = haversineDistance(
                    points[i].point.latitude,
                    points[i].point.longitude,
                    points[j].point.latitude,
                    points[j].point.longitude
                )

                if (d < nearest) nearest = d
            }

            if (nearest != Double.MAX_VALUE) nearestDistances += nearest
        }
        val sigma = max(median(nearestDistances), 1.0)

        val weighted = points.map { lp ->
            var density = 0.0

            points.forEach { neighbour ->
                val d = haversineDistance(
                    lp.point.latitude,
                    lp.point.longitude,
                    neighbour.point.latitude,
                    neighbour.point.longitude
                )

                density += exp(-(d * d) / (2 * sigma * sigma))
            }

            WeightedIntersection(lp.point, density, lp.label, lp.timestamp)
        }

        val maxWeight = weighted.maxOf { it.weight }

        return weighted.map { it.copy(weight = it.weight / maxWeight) }
    }

    private fun calculateConfidence(
        center: GeoPoint,
        intersections: List<WeightedIntersection>
    ): Double {
        if (intersections.isEmpty()) return 0.0

        val averageDistance = intersections.map {
            haversineDistance(
                center.latitude,
                center.longitude,
                it.point.latitude,
                it.point.longitude
            )
        }.average()

        return when {
            averageDistance <= CONFIDENCE_DISTANCE_MIN_M -> 100.0
            averageDistance >= CONFIDENCE_DISTANCE_MAX_M -> 0.0
            else -> 100.0 * (1 - (averageDistance - CONFIDENCE_DISTANCE_MIN_M) / (CONFIDENCE_DISTANCE_MAX_M - CONFIDENCE_DISTANCE_MIN_M))
        }
    }

    private class GraphNode(val point: LabeledPoint) {
        val neighbours: MutableList<GraphNode> = mutableListOf()
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0

        val sorted = values.sorted()

        return if (sorted.size % 2 == 0) {
            val mid = sorted.size / 2
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[sorted.size / 2]
        }
    }

    private fun haversineDistance(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val R = 6371000.0

        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a =
            sin(dLat / 2).pow(2) +
                    cos(Math.toRadians(lat1)) *
                    cos(Math.toRadians(lat2)) *
                    sin(dLon / 2).pow(2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return R * c
    }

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