package com.kinetra.app.tracking.model

import com.kinetra.app.wearable.WearableBrand
import java.util.Locale

/**
 * Supported athletic tracking modes.
 */
enum class ActivityType(
    val displayName: String,
    val met: Float,
    val usesPhoneGps: Boolean = true
) {
    RUNNING("Running", 9.8f, usesPhoneGps = true),
    WALKING("Walking", 3.8f, usesPhoneGps = true),
    CYCLING("Cycling", 7.5f, usesPhoneGps = true),
    GENERAL_WORKOUT("General Workout", 6.0f, usesPhoneGps = true),
    INDOOR_WORKOUT("Indoor / Treadmill", 7.0f, usesPhoneGps = false),
    SWIMMING("Swimming", 8.0f, usesPhoneGps = false)
}

/**
 * State machine for live workouts.
 */
enum class TrackingState {
    IDLE,
    TRACKING,
    PAUSED,
    FINISHED
}

/**
 * GPS Accuracy classifications.
 */
enum class GpsAccuracyLevel(val label: String) {
    UNAVAILABLE("No GPS Fix"),
    POOR("Poor (>25m)"),
    MODERATE("Moderate (10-25m)"),
    GOOD("Good (<10m)")
}

/**
 * Distinct, honest GPS connection statuses for UI & diagnostics.
 */
enum class GpsConnectionStatus(val label: String) {
    PERMISSION_REQUIRED("Location permission required"),
    LOCATION_DISABLED("Location services disabled"),
    SEARCHING("Searching for GPS"),
    WEAK("GPS signal weak"),
    CONNECTED("GPS connected"),
    UNAVAILABLE("GPS unavailable")
}

/**
 * Real-time GPS signal status.
 */
data class GpsSignalStatus(
    val accuracyMeters: Float? = null,
    val level: GpsAccuracyLevel = GpsAccuracyLevel.UNAVAILABLE,
    val isGpsEnabled: Boolean = true,
    val lastFixTimestamp: Long = 0L
)

/**
 * High-precision GPS waypoint.
 */
data class GpsPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val accuracyMeters: Float = 0f,
    val speedMps: Float = 0f,
    val hasAltitude: Boolean = false
)

/**
 * Live calculated metrics displayed on the HUD.
 */
data class LiveMetrics(
    val durationSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedKmh: Float = 0f,
    val averageSpeedKmh: Float = 0f,
    val averagePaceSecondsPerKm: Float = 0f,
    val calories: Int = 0,
    val heartRate: Int? = null,
    val heartRateZone: String = "N/A",
    val heartRateSourceLabel: String = "Heart Rate Unavailable",
    val activeCadenceSpm: Int = 0,
    val steps: Int? = null,
    val stepsSourceLabel: String = "Unavailable",
    val elevationGainMeters: Double? = null,
    val sourceDeviceName: String = "Phone GPS & Sensors",
    val watchSourceStatus: com.kinetra.app.wearable.WatchSourceStatus = com.kinetra.app.wearable.WatchSourceStatus.PHONE_FALLBACK,
    val watchStatusBanner: String = "Phone GPS & sensors active",
    val caloriesSourceLabel: String = "Estimated (MET)",
    val gpsSourceLabel: String = "Phone GPS",
    val distanceSourceLabel: String = "Phone GPS",
    val gpsAccuracyMeters: Float? = null,
    val gpsAccuracyLevel: GpsAccuracyLevel = GpsAccuracyLevel.UNAVAILABLE,
    val gpsConnectionStatus: GpsConnectionStatus = GpsConnectionStatus.SEARCHING,
    val gpsDiagnosticMessage: String? = null,
    val isGpsEnabled: Boolean = true,
    val isAutoPaused: Boolean = false,
    val isStationary: Boolean = false,
    val isAutoPauseEnabled: Boolean = true,
    val isVoiceUpdatesEnabled: Boolean = true,
    val isBackgroundTrackingActive: Boolean = false
) {
    val formattedDuration: String
        get() {
            val hours = durationSeconds / 3600
            val minutes = (durationSeconds % 3600) / 60
            val seconds = durationSeconds % 60
            return if (hours > 0) {
                String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }

    val formattedDistanceKm: String
        get() = String.format(Locale.US, "%.2f", distanceMeters / 1000.0)

    val formattedPace: String
        get() {
            if (distanceMeters < 20 || averagePaceSecondsPerKm <= 0 || averagePaceSecondsPerKm > 3600) {
                return "--'--\""
            }
            val paceMin = (averagePaceSecondsPerKm / 60).toInt()
            val paceSec = (averagePaceSecondsPerKm % 60).toInt()
            return String.format(Locale.US, "%d'%02d\"", paceMin, paceSec)
        }

    val formattedSpeed: String
        get() = if (currentSpeedKmh > 0.2f) {
            String.format(Locale.US, "%.1f", currentSpeedKmh)
        } else {
            "--"
        }

    val formattedAverageSpeed: String
        get() = if (distanceMeters >= 20 && durationSeconds > 0 && averageSpeedKmh > 0f) {
            String.format(Locale.US, "%.1f km/h", averageSpeedKmh)
        } else {
            "-- km/h"
        }

    val formattedElevation: String
        get() = elevationGainMeters?.takeIf { it >= 1.0 }?.let { "${it.toInt()} m" } ?: "--"

    val formattedGpsAccuracy: String
        get() {
            return if (gpsAccuracyMeters != null && isGpsEnabled && gpsAccuracyLevel != GpsAccuracyLevel.UNAVAILABLE) {
                "±${gpsAccuracyMeters.toInt()}m"
            } else {
                "--"
            }
        }
}

/**
 * Snapshot of an in-progress workout for crash/interruption recovery.
 */
data class ActiveSessionSnapshot(
    val sessionId: String,
    val activityType: ActivityType,
    val startTimeMillis: Long,
    val lastUpdatedMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val calories: Int,
    val routeCoordinates: List<GpsPoint> = emptyList(),
    val isAutoPauseEnabled: Boolean = true,
    val isVoiceEnabled: Boolean = true
)

/**
 * Stored workout session record.
 */
data class WorkoutSession(
    val id: String,
    val activityType: ActivityType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val averageSpeedKmh: Float,
    val averagePaceFormatted: String,
    val caloriesBurned: Int,
    val averageHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val routeCoordinates: List<GpsPoint> = emptyList(),
    val wearableBrand: WearableBrand = WearableBrand.PHONE_FALLBACK,
    val isSyncedToBackend: Boolean = false,
    val backendActivityId: Int? = null,
    val steps: Int? = null,
    val elevationGainMeters: Double? = null,
    val sourceType: String = "gps_estimate",
    val plannedRouteName: String? = null,
    val externalHealthConnectId: String? = null,
    val healthConnectSourceLabel: String? = null,
    val enrichedFromHealthConnect: Boolean = false,
    val hasDistanceMetric: Boolean = true
)
