package com.namazvakti.app.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class SolarPosition(
    val azimuthDeg: Double,
    val altitudeDeg: Double,
    val isDaylight: Boolean
)

/**
 * Computes true-north Qibla bearing (degrees clockwise from North, 0..360),
 * great-circle distance (km) to the Kaaba in Makkah, real-time solar azimuth
 * for Sun-based Qibla verification, and geodesic map-line coordinates.
 */
object QiblaCalculator {
    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088

    fun bearingDegrees(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return ((theta % 360.0) + 360.0) % 360.0
    }

    fun distanceKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /** Signed shortest angular difference (-180..+180) from current heading to Qibla. */
    fun signedAngleDifference(currentHeadingDeg: Double, qiblaBearingDeg: Double): Double {
        var diff = (qiblaBearingDeg - currentHeadingDeg) % 360.0
        if (diff > 180.0) diff -= 360.0
        if (diff < -180.0) diff += 360.0
        return diff
    }

    fun cardinalDirectionTr(bearingDeg: Double): String {
        val dirs = arrayOf("K", "KD", "D", "GD", "G", "GB", "B", "KB")
        val idx = (((bearingDeg % 360.0) + 360.0) % 360.0 / 45.0 + 0.5).toInt() % 8
        return dirs[idx]
    }

    /**
     * Computes exact solar azimuth (0..360 clockwise from true North) and elevation angle
     * at [epochMillis] for Sun-based Qibla cross-checking when indoor magnetic interference exists.
     */
    fun solarPosition(epochMillis: Long, latitude: Double, longitude: Double): SolarPosition {
        val jd = epochMillis / 86_400_000.0 + 2440587.5
        val d = jd - 2451545.0
        val g = Math.toRadians(norm360(357.529 + 0.98560028 * d))
        val q = norm360(280.459 + 0.98564736 * d)
        val l = Math.toRadians(norm360(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val e = Math.toRadians(23.439 - 0.00000036 * d)

        val decl = asin(sin(e) * sin(l))
        val ra = norm360(Math.toDegrees(atan2(cos(e) * sin(l), cos(l))))
        val gmst = norm360(280.46061837 + 360.98564736629 * d)
        var haDeg = norm360(gmst + longitude - ra)
        if (haDeg > 180.0) haDeg -= 360.0
        val ha = Math.toRadians(haDeg)
        val lat = Math.toRadians(latitude)

        val sinAlt = (sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(ha)).coerceIn(-1.0, 1.0)
        val altitudeDeg = Math.toDegrees(asin(sinAlt))
        val azY = -sin(ha) * cos(decl)
        val azX = sin(decl) * cos(lat) - cos(decl) * sin(lat) * cos(ha)
        val azimuthDeg = norm360(Math.toDegrees(atan2(azY, azX)))

        return SolarPosition(
            azimuthDeg = azimuthDeg,
            altitudeDeg = altitudeDeg,
            isDaylight = altitudeDeg > 0.0
        )
    }

    /**
     * Generates spherical great-circle intermediate (lat, lon) coordinates from user to Kaaba
     * for offline geodesic map-line visualization.
     */
    fun geodesicPointsToKaaba(latitude: Double, longitude: Double, steps: Int = 20): List<Pair<Double, Double>> {
        val n = steps.coerceAtLeast(2)
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val d = 2.0 * asin(
            sqrt(
                sin((lat2 - lat1) / 2.0).pow(2) +
                    cos(lat1) * cos(lat2) * sin((lon2 - lon1) / 2.0).pow(2)
            ).coerceIn(0.0, 1.0)
        )
        if (d < 1e-6) {
            return listOf(latitude to longitude, KAABA_LAT to KAABA_LON)
        }

        val sinD = sin(d)
        if (abs(sinD) < 1e-6) {
            return listOf(latitude to longitude, KAABA_LAT to KAABA_LON)
        }
        return (0..n).map { i ->
            val f = i.toDouble() / n.toDouble()
            val a = sin((1.0 - f) * d) / sinD
            val b = sin(f * d) / sinD
            val x = a * cos(lat1) * cos(lon1) + b * cos(lat2) * cos(lon2)
            val y = a * cos(lat1) * sin(lon1) + b * cos(lat2) * sin(lon2)
            val z = a * sin(lat1) + b * sin(lat2)
            val lat = Math.toDegrees(atan2(z, sqrt(x * x + y * y)))
            val lon = Math.toDegrees(atan2(y, x))
            lat to lon
        }
    }

    private fun norm360(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
}
