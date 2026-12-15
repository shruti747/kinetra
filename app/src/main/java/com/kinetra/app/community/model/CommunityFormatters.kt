package com.kinetra.app.community.model

import java.util.Locale

object CommunityFormatters {

    fun formatDurationSeconds(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%dh %02dm", h, m)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun formatDistanceKm(km: Double): String {
        return String.format(Locale.US, "%.2f km", km)
    }

    fun formatPrimaryActivityMetric(
        activityType: String,
        distanceKm: Double,
        durationSeconds: Long,
        averagePace: String?,
        averageSpeedKmh: Double
    ): String {
        return if (activityType.equals("cycling", ignoreCase = true)) {
            val speed = if (averageSpeedKmh > 0.0) averageSpeedKmh else {
                val hrs = durationSeconds / 3600.0
                if (hrs > 0) distanceKm / hrs else 0.0
            }
            String.format(Locale.US, "%.1f km/h", speed)
        } else {
            averagePace?.takeIf { it.isNotBlank() } ?: run {
                if (distanceKm > 0.02) {
                    val paceSec = (durationSeconds / distanceKm).toInt()
                    String.format(Locale.US, "%d'%02d\" /km", paceSec / 60, paceSec % 60)
                } else {
                    "--'--\""
                }
            }
        }
    }

    fun formatChallengeMetricTarget(goalMetric: String, value: Double): String {
        return when (goalMetric) {
            "distance_km" -> String.format(Locale.US, "%.1f km", value)
            "workouts_count" -> "${value.toInt()} workouts"
            "active_minutes" -> "${value.toInt()} min"
            else -> value.toString()
        }
    }

    fun formatRankChangeLabel(rankChange: Int?): String {
        return when {
            rankChange == null -> "NEW"
            rankChange > 0 -> "+$rankChange"
            rankChange < 0 -> "$rankChange"
            else -> "-"
        }
    }

    fun sanitizeClientComment(raw: String): String {
        return raw.trim().take(500)
    }

    fun isShareAllowedForViewer(
        visibility: String,
        authorId: Int,
        viewerId: Int,
        viewerFollowsAuthor: Boolean,
        viewerMemberClubIds: Set<Int>,
        shareClubId: Int?
    ): Boolean {
        if (authorId == viewerId) return true
        return when (visibility.lowercase(Locale.US)) {
            "public" -> true
            "friends" -> viewerFollowsAuthor
            "club" -> shareClubId != null && viewerMemberClubIds.contains(shareClubId)
            else -> false // private
        }
    }
}
