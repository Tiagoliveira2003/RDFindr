package com.example.radiogoniometryapp.utils

import com.example.radiogoniometryapp.model.Measurement
import kotlin.math.*

object Triangulation {
    fun calculateIntersection(measurements: List<Measurement>): Pair<Double, Double>? {
        if (measurements.size < 2) return null

        val m1 = measurements[0]
        val m2 = measurements[1]

        val lat1 = Math.toRadians(m1.lat)
        val lon1 = Math.toRadians(m1.lon)
        val brng1 = Math.toRadians(m1.azimuth.toDouble())

        val lat2 = Math.toRadians(m2.lat)
        val lon2 = Math.toRadians(m2.lon)
        val brng2 = Math.toRadians(m2.azimuth.toDouble())

        // 1 ==================================================================================================================================
        val dLat = lat2 - lat1
        val dLon = lon2 - lon1

        val dist = 2 * asin(sqrt(sin(dLat/2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon/2).pow(2)))
        if (dist == 0.0) return null

        // 2 ==================================================================================================================================
        val brngA = acos((sin(lat2) - sin(lat1) * cos(dist)) / (sin(dist) * cos(lat1)))
        val brngB = acos((sin(lat1) - sin(lat2) * cos(dist)) / (sin(dist) * cos(lat2)))

        // 3 ==================================================================================================================================
        val brng12 = if (sin(lon2 - lon1) > 0) brngA else 2 * PI - brngA

        // 4 ==================================================================================================================================
        val brng21 = if (sin(lon2 - lon1) > 0) 2 * PI - brngB else brngB

        // 5 e 6 ==============================================================================================================================
        val alpha1 = (brng1 - brng12 + PI) % (2 * PI) - PI
        val alpha2 = (brng21 - brng2 + PI) % (2 * PI) - PI

        if (sin(alpha1) == 0.0 && sin(alpha2) == 0.0) return null
        if (sin(alpha1) * sin(alpha2) < 0) return null

        val alpha3 = acos(-cos(alpha1) * cos(alpha2) + sin(alpha1) * sin(alpha2) * cos(dist))
        val dist13 = atan2(sin(dist) * sin(alpha1) * sin(alpha2), cos(alpha2) + cos(alpha1) * cos(alpha3))

        // 7 ==================================================================================================================================
        val lat3 = asin(sin(lat1) * cos(dist13) + cos(lat1) * sin(dist13) * cos(brng1))
        // 8 ==================================================================================================================================
        val dLon13 = atan2(sin(brng1) * sin(dist13) * cos(lat1), cos(dist13) - sin(lat1) * sin(lat3))
        val lon3 = lon1 + dLon13

        return Pair(Math.toDegrees(lat3), Math.toDegrees(lon3))
    }
}