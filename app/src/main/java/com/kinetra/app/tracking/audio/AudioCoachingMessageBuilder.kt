package com.kinetra.app.tracking.audio

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.LiveMetrics
import java.util.Locale

/**
 * Builds natural, grammatically correct spoken announcements for KINETRA Audio-Assisted Coaching.
 *
 * Designed to provide an encouraging, informative coaching voice inspired by Nike Run Club,
 * formatted naturally for Android Text-to-Speech without raw decimal readings or robotic syntax.
 */
object AudioCoachingMessageBuilder {

    private val motivationalPhrases = listOf(
        "Great progress! Keep up the consistency.",
        "You're doing amazing. Keep moving!",
        "You're getting closer to your goal!",
        "Strong rhythm! Keep up the momentum.",
        "Great work! Stay focused and strong.",
        "Pushing forward! Excellent pacing."
    )

    /**
     * Spoken message announced when the athlete starts an activity.
     */
    fun buildStartMessage(activityType: ActivityType): String {
        return when (activityType) {
            ActivityType.RUNNING -> "Running activity started. Have a great workout!"
            ActivityType.WALKING -> "Walking activity started. Let's get moving!"
            ActivityType.CYCLING -> "Cycling activity started. Ride safely!"
            ActivityType.GENERAL_WORKOUT -> "Workout started. Let's get moving!"
            ActivityType.INDOOR_WORKOUT -> "Indoor training activity started. Let's get moving!"
            ActivityType.SWIMMING -> "Swimming activity started. Have a great swim!"
        }
    }

    /**
     * Spoken message announced at each configured distance or time milestone during an active workout.
     *
     * @param activityType The current sport mode (Running, Walking, Cycling, etc.)
     * @param metrics The live tracking metrics from the tracking service.
     * @param milestoneIndex The consecutive count of milestones passed (used for occasional motivation).
     */
    fun buildIntervalMessage(
        activityType: ActivityType,
        metrics: LiveMetrics,
        milestoneIndex: Int = 1
    ): String {
        val parts = mutableListOf<String>()

        // 1. Distance announcement (if reliable)
        if (metrics.distanceMeters >= 50.0) {
            val distSpeech = formatDistanceSpeech(metrics.distanceMeters)
            parts.add("You've completed $distSpeech.")
        }

        // 2. Activity-specific metric: Pace for Running/Walking, Speed for Cycling
        when (activityType) {
            ActivityType.RUNNING -> {
                val paceSpeech = formatPaceSpeech(metrics.averagePaceSecondsPerKm)
                if (paceSpeech != null) {
                    parts.add("Your average running pace is $paceSpeech.")
                }
            }
            ActivityType.WALKING -> {
                val paceSpeech = formatPaceSpeech(metrics.averagePaceSecondsPerKm)
                if (paceSpeech != null) {
                    parts.add("Your average walking pace is $paceSpeech.")
                }
            }
            ActivityType.CYCLING -> {
                val speedSpeech = formatSpeedSpeech(metrics.currentSpeedKmh)
                if (speedSpeech != null) {
                    parts.add("Your average speed is $speedSpeech.")
                }
            }
            ActivityType.GENERAL_WORKOUT, ActivityType.INDOOR_WORKOUT, ActivityType.SWIMMING -> {
                // For non-GPS or general workout, announce heart rate only if available
                if (metrics.heartRate != null && metrics.heartRate > 40) {
                    parts.add("Current heart rate is ${metrics.heartRate} beats per minute.")
                }
            }
        }

        // 3. Duration announcement (if active for at least 30 seconds)
        if (metrics.durationSeconds >= 30L) {
            val durationSpeech = formatDurationSpeech(metrics.durationSeconds)
            parts.add("You've been active for $durationSpeech.")
        }

        // 4. Occasional, non-annoying motivational boost (every 2nd milestone, alternating phrases)
        if (milestoneIndex > 0 && milestoneIndex % 2 == 0) {
            val motivation = getMotivationalPhrase(milestoneIndex)
            parts.add(motivation)
        }

        return parts.joinToString(" ")
    }

    /**
     * Spoken message announced when the workout is paused.
     */
    fun buildPauseMessage(): String {
        return "Workout paused. Take your time."
    }

    /**
     * Spoken message announced when the workout resumes.
     */
    fun buildResumeMessage(): String {
        return "Workout resumed. Let's continue!"
    }

    /**
     * Spoken message announced when the workout is completed and saved.
     */
    fun buildFinishMessage(activityType: ActivityType, metrics: LiveMetrics): String {
        val parts = mutableListOf("Workout completed. Great job!")

        if (metrics.distanceMeters >= 50.0) {
            val dist = formatDistanceSpeech(metrics.distanceMeters)
            val dur = formatDurationSpeech(metrics.durationSeconds)
            parts.add("Total distance: $dist. Total time: $dur.")
        } else if (metrics.durationSeconds > 0L) {
            val dur = formatDurationSpeech(metrics.durationSeconds)
            parts.add("Total time: $dur.")
        }

        return parts.joinToString(" ")
    }

    /**
     * Natural distance pronunciation (e.g. "1 kilometre", "2 kilometres", "3.5 kilometres").
     */
    fun formatDistanceSpeech(distanceMeters: Double): String {
        val km = distanceMeters / 1000.0
        val roundedOneDecimal = Math.round(km * 10.0) / 10.0

        return if (roundedOneDecimal == 1.0) {
            "1 kilometre"
        } else if (roundedOneDecimal % 1.0 == 0.0) {
            "${roundedOneDecimal.toInt()} kilometres"
        } else {
            String.format(Locale.US, "%.1f kilometres", roundedOneDecimal)
        }
    }

    /**
     * Natural duration pronunciation (e.g. "15 minutes", "1 hour and 5 minutes", "45 seconds").
     */
    fun formatDurationSpeech(durationSeconds: Long): String {
        if (durationSeconds <= 0L) return "0 seconds"

        val hours = durationSeconds / 3600
        val minutes = (durationSeconds % 3600) / 60
        val seconds = durationSeconds % 60

        val parts = mutableListOf<String>()

        if (hours > 0) {
            parts.add(if (hours == 1L) "1 hour" else "$hours hours")
        }

        if (minutes > 0) {
            parts.add(if (minutes == 1L) "1 minute" else "$minutes minutes")
        }

        if (hours == 0L && minutes == 0L && seconds > 0) {
            parts.add(if (seconds == 1L) "1 second" else "$seconds seconds")
        }

        return when (parts.size) {
            0 -> "0 seconds"
            1 -> parts[0]
            2 -> "${parts[0]} and ${parts[1]}"
            else -> parts.joinToString(", ")
        }
    }

    /**
     * Natural pace pronunciation (e.g. "6 minutes 30 seconds per kilometre", "5 minutes per kilometre").
     */
    fun formatPaceSpeech(paceSecondsPerKm: Float): String? {
        if (paceSecondsPerKm <= 60f || paceSecondsPerKm > 3600f) {
            return null // Unreliable or out of athletic bounds
        }

        val paceMin = (paceSecondsPerKm / 60).toInt()
        val paceSec = (paceSecondsPerKm % 60).toInt()

        return if (paceSec == 0) {
            if (paceMin == 1) "1 minute per kilometre" else "$paceMin minutes per kilometre"
        } else {
            val minText = if (paceMin == 1) "1 minute" else "$paceMin minutes"
            val secText = if (paceSec == 1) "1 second" else "$paceSec seconds"
            "$minText $secText per kilometre"
        }
    }

    /**
     * Natural speed pronunciation (e.g. "24 kilometres per hour", "24.5 kilometres per hour").
     */
    fun formatSpeedSpeech(speedKmh: Float): String? {
        if (speedKmh <= 0.8f || speedKmh > 150f) {
            return null // Stationary or invalid reading
        }

        val rounded = Math.round(speedKmh * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()} kilometres per hour"
        } else {
            String.format(Locale.US, "%.1f kilometres per hour", rounded)
        }
    }

    /**
     * Returns a non-repetitive motivational phrase based on the milestone index.
     */
    fun getMotivationalPhrase(milestoneIndex: Int): String {
        val index = (milestoneIndex / 2 - 1).coerceAtLeast(0) % motivationalPhrases.size
        return motivationalPhrases[index]
    }
}
