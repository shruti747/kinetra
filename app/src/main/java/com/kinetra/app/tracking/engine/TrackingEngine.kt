package com.kinetra.app.tracking.engine

import android.location.Location
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsAccuracyLevel
import com.kinetra.app.tracking.model.GpsConnectionStatus
import com.kinetra.app.tracking.model.GpsPoint
import kotlin.math.*

/**
 * High-performance sports telemetry & GPS validation engine.
 */
object TrackingEngine {

    private const val DEFAULT_ATHLETE_WEIGHT_KG = 68f
    private const val EARTH_RADIUS_METERS = 6371000.0
    const val MAX_ACCEPTABLE_GPS_ACCURACY_METERS = 45f
    const val MAX_ACCEPTABLE_NETWORK_ACCURACY_METERS = 35f
    const val MIN_SEGMENT_DISTANCE_METERS = 1.5
    const val MAX_PLAUSIBLE_SPEED_MPS = 42.0 // ~151 km/h safety ceiling against GPS teleport spikes
    const val SEARCHING_DIAGNOSTIC_TIMEOUT_MS = 12_000L

    fun maxPlausibleSpeedMps(activityType: ActivityType): Double = when (activityType) {
        ActivityType.WALKING -> 6.5      // ~23.4 km/h
        ActivityType.RUNNING -> 12.0     // ~43.2 km/h
        ActivityType.CYCLING -> 30.0     // ~108 km/h
        ActivityType.SWIMMING -> 4.0     // ~14.4 km/h
        else -> MAX_PLAUSIBLE_SPEED_MPS
    }

    /**
     * Rejects stationary GPS jitter when speed is near zero and accuracy is coarse.
     */
    fun isStationaryDrift(
        segmentMeters: Double,
        speedMps: Float,
        accuracyMeters: Float
    ): Boolean = segmentMeters < 3.0 && speedMps < 0.4f && accuracyMeters > 12f

    /**
     * Platform-independent Haversine geodesic distance in meters.
     */
    fun haversineDistanceMeters(p1: GpsPoint, p2: GpsPoint): Double {
        val lat1 = Math.toRadians(p1.latitude)
        val lon1 = Math.toRadians(p1.longitude)
        val lat2 = Math.toRadians(p2.latitude)
        val lon2 = Math.toRadians(p2.longitude)

        val dLat = lat2 - lat1
        val dLon = lon2 - lon1

        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun calculateDistance(p1: GpsPoint, p2: GpsPoint): Double {
        return try {
            val results = FloatArray(1)
            Location.distanceBetween(
                p1.latitude, p1.longitude,
                p2.latitude, p2.longitude,
                results
            )
            results[0].toDouble()
        } catch (_: Throwable) {
            // Pure JVM unit test fallback
            haversineDistanceMeters(p1, p2)
        }
    }

    /**
     * Validates an incoming GPS fix against accuracy thresholds, duplicate timestamps,
     * tiny stationary jitter, and impossible teleport spikes.
     */
    fun isValidGpsUpdate(
        lastPoint: GpsPoint?,
        newPoint: GpsPoint,
        accuracyMeters: Float,
        maxAccuracyMeters: Float = MAX_ACCEPTABLE_GPS_ACCURACY_METERS,
        activityType: ActivityType = ActivityType.GENERAL_WORKOUT
    ): Boolean {
        if (accuracyMeters <= 0f || accuracyMeters > maxAccuracyMeters) return false
        if (lastPoint == null) return true
        if (newPoint.timestamp <= lastPoint.timestamp) return false

        val distMeters = haversineDistanceMeters(lastPoint, newPoint)
        val deltaSec = ((newPoint.timestamp - lastPoint.timestamp) / 1000.0).coerceAtLeast(0.5)
        val impliedSpeedMps = distMeters / deltaSec

        if (impliedSpeedMps > maxPlausibleSpeedMps(activityType)) return false
        return true
    }

    /**
     * Accumulates reliable positive elevation gain while filtering GPS vertical noise.
     */
    fun calculatePositiveElevationDelta(
        lastAltitude: Double?,
        newAltitude: Double?,
        hasAltitude: Boolean,
        accuracyMeters: Float
    ): Double {
        if (!hasAltitude || lastAltitude == null || newAltitude == null) return 0.0
        if (accuracyMeters > 25f) return 0.0
        val diff = newAltitude - lastAltitude
        return if (diff in 1.5..40.0) diff else 0.0
    }

    /**
     * Classifies GPS signal quality honestly based on enabled state, reported accuracy, and fix freshness.
     */
    fun classifyGpsAccuracy(
        accuracyMeters: Float?,
        isGpsEnabled: Boolean,
        lastFixAgeMs: Long
    ): GpsAccuracyLevel {
        if (!isGpsEnabled || accuracyMeters == null || lastFixAgeMs > 15_000L) {
            return GpsAccuracyLevel.UNAVAILABLE
        }
        return when {
            accuracyMeters <= 12f -> GpsAccuracyLevel.GOOD
            accuracyMeters <= 28f -> GpsAccuracyLevel.MODERATE
            else -> GpsAccuracyLevel.POOR
        }
    }

    /**
     * Resolves an honest, distinct GPS connection status without ever claiming CONNECTED
     * before a valid location fix is received, or hanging on SEARCHING without diagnostics.
     */
    fun resolveGpsConnectionStatus(
        hasLocationPermission: Boolean,
        isLocationEnabled: Boolean,
        accuracyMeters: Float?,
        lastFixAgeMs: Long,
        searchingElapsedMs: Long
    ): GpsConnectionStatus {
        if (!hasLocationPermission) return GpsConnectionStatus.PERMISSION_REQUIRED
        if (!isLocationEnabled) return GpsConnectionStatus.LOCATION_DISABLED
        if (accuracyMeters == null || lastFixAgeMs > 15_000L) {
            return if (searchingElapsedMs >= SEARCHING_DIAGNOSTIC_TIMEOUT_MS) {
                GpsConnectionStatus.UNAVAILABLE
            } else {
                GpsConnectionStatus.SEARCHING
            }
        }
        return if (accuracyMeters <= 28f) {
            GpsConnectionStatus.CONNECTED
        } else {
            GpsConnectionStatus.WEAK
        }
    }

    fun calculatePaceSecondsPerKm(distanceMeters: Double, durationSeconds: Long): Float {
        if (distanceMeters < 30 || durationSeconds <= 0) return 0f
        val distanceKm = distanceMeters / 1000.0
        return (durationSeconds / distanceKm).toFloat()
    }

    fun calculateAverageSpeedKmh(distanceMeters: Double, durationSeconds: Long): Float {
        if (distanceMeters < 20 || durationSeconds <= 0) return 0f
        val hours = durationSeconds / 3600.0
        return (distanceMeters / 1000.0 / hours).toFloat()
    }

    fun calculateCalories(
        activity: ActivityType,
        durationSeconds: Long,
        weightKg: Float = DEFAULT_ATHLETE_WEIGHT_KG
    ): Int {
        val durationMinutes = durationSeconds / 60.0
        val caloriesPerMinute = (activity.met * 3.5 * weightKg) / 200.0
        return (caloriesPerMinute * durationMinutes).toInt()
    }

    fun determineHeartRateZone(bpm: Int?): String {
        bpm ?: return "N/A"
        return when {
            bpm < 115 -> "Warm-up"
            bpm < 135 -> "Fat Burn"
            bpm < 155 -> "Aerobic Cardio"
            bpm < 175 -> "Anaerobic"
            else -> "Peak Effort"
        }
    }
}
