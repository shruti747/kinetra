package com.kinetra.app.tracking.hydration

import com.kinetra.app.tracking.model.ActivityType
import java.util.Locale
import kotlin.math.ceil

enum class HydrationReminderMode(val label: String) {
    TIME("Time"),
    DISTANCE("Distance"),
    BOTH("Both")
}

object HydrationIntervalPresets {
    val TIME_MINUTES = listOf(10, 15, 20, 30)
    val DISTANCE_KM = listOf(1.0, 2.0, 3.0, 5.0)

    const val MIN_CUSTOM_TIME_MINUTES = 1
    const val MAX_CUSTOM_TIME_MINUTES = 180
    const val MIN_CUSTOM_DISTANCE_KM = 0.2
    const val MAX_CUSTOM_DISTANCE_KM = 100.0
    const val SNOOZE_DURATION_SECONDS = 300L
    const val MIN_COOLDOWN_ACTIVE_SECONDS = 60L

    fun validateTimeMinutes(minutes: Int): Int? =
        minutes.takeIf { it in MIN_CUSTOM_TIME_MINUTES..MAX_CUSTOM_TIME_MINUTES }

    fun validateDistanceKm(km: Double): Double? =
        km.takeIf { !it.isNaN() && !it.isInfinite() && it in MIN_CUSTOM_DISTANCE_KM..MAX_CUSTOM_DISTANCE_KM }
}

data class HydrationSportPreference(
    val enabled: Boolean = false,
    val mode: HydrationReminderMode = HydrationReminderMode.TIME,
    val timeIntervalMinutes: Int = 15,
    val distanceIntervalKm: Double = 2.0
) {
    val timeIntervalSeconds: Long
        get() = timeIntervalMinutes.coerceIn(
            HydrationIntervalPresets.MIN_CUSTOM_TIME_MINUTES,
            HydrationIntervalPresets.MAX_CUSTOM_TIME_MINUTES
        ) * 60L

    val distanceIntervalMeters: Double
        get() = distanceIntervalKm.coerceIn(
            HydrationIntervalPresets.MIN_CUSTOM_DISTANCE_KM,
            HydrationIntervalPresets.MAX_CUSTOM_DISTANCE_KM
        ) * 1000.0

    fun summaryLabel(): String {
        if (!enabled) return "Off"
        return when (mode) {
            HydrationReminderMode.TIME -> "Every $timeIntervalMinutes min"
            HydrationReminderMode.DISTANCE -> "Every ${formatKm(distanceIntervalKm)} km"
            HydrationReminderMode.BOTH -> "Every $timeIntervalMinutes min or ${formatKm(distanceIntervalKm)} km"
        }
    }

    companion object {
        fun defaultFor(activityType: ActivityType): HydrationSportPreference = when (activityType) {
            ActivityType.WALKING -> HydrationSportPreference(
                enabled = false,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 20,
                distanceIntervalKm = 2.0
            )
            ActivityType.RUNNING -> HydrationSportPreference(
                enabled = false,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 15,
                distanceIntervalKm = 2.0
            )
            ActivityType.CYCLING -> HydrationSportPreference(
                enabled = false,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 15,
                distanceIntervalKm = 5.0
            )
            else -> HydrationSportPreference(enabled = false)
        }

        fun formatKm(km: Double): String {
            return if (km % 1.0 == 0.0) {
                km.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", km)
            }
        }
    }
}

enum class HydrationTriggerReason {
    TIME,
    DISTANCE,
    BOTH,
    SNOOZE
}

data class HydrationTriggerEvent(
    val reason: HydrationTriggerReason,
    val activeSecondsAtTrigger: Long,
    val distanceMetersAtTrigger: Double,
    val title: String = "KINETRA Hydration Reminder",
    val message: String
)

data class HydrationSessionSnapshot(
    val preference: HydrationSportPreference,
    val nextTimeTriggerSeconds: Long?,
    val nextDistanceTriggerMeters: Double?,
    val snoozeTriggerActiveSeconds: Long?,
    val lastTriggeredActiveSeconds: Long?,
    val triggerCount: Int
)

data class HydrationProgressStatus(
    val isEnabled: Boolean = false,
    val mode: HydrationReminderMode = HydrationReminderMode.TIME,
    val isPaused: Boolean = false,
    val isSnoozed: Boolean = false,
    val remainingTimeSeconds: Long? = null,
    val nextDistanceTargetMeters: Double? = null,
    val remainingDistanceMeters: Double? = null,
    val triggerCount: Int = 0
) {
    fun formatNextReminderText(): String? {
        if (!isEnabled) return null
        if (isSnoozed && remainingTimeSeconds != null) {
            val mins = ceil(remainingTimeSeconds / 60.0).toInt().coerceAtLeast(1)
            return if (isPaused) "Snoozed ($mins min • Paused)" else "Snoozed: In $mins min"
        }

        val timePart = remainingTimeSeconds?.let { secs ->
            val mins = ceil(secs / 60.0).toInt().coerceAtLeast(1)
            "In $mins min"
        }
        val distPart = nextDistanceTargetMeters?.let { targetM ->
            "At ${HydrationSportPreference.formatKm(targetM / 1000.0)} km"
        }

        val base = when {
            timePart != null && distPart != null -> "$timePart • $distPart"
            timePart != null -> timePart
            distPart != null -> distPart
            else -> return null
        }
        return if (isPaused) "$base (Paused)" else base
    }
}
