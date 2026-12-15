package com.kinetra.app.tracking.repository

import com.kinetra.app.community.model.ActivityLiveBatchRequest
import com.kinetra.app.community.model.LiveGpsPointDto
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.LiveMetrics
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.wearable.WearableBrand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Coordinates 10–15s live GPS/metric batch uploads and offline retry queue
 * against the authenticated KINETRA PHP backend (`activity_live_batch.php`).
 */
object LiveActivitySyncManager {

    private val syncMutex = Mutex()
    private val api get() = RetrofitClient.communityApi

    private fun formatServerTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date(if (millis > 0L) millis else System.currentTimeMillis()))
    }

    private fun normalizeActivityTypeApi(type: ActivityType): String = when (type) {
        ActivityType.RUNNING -> "running"
        ActivityType.WALKING -> "walking"
        ActivityType.CYCLING -> "cycling"
        ActivityType.SWIMMING -> "swimming"
        ActivityType.GENERAL_WORKOUT, ActivityType.INDOOR_WORKOUT -> "general_workout"
    }

    private fun mapPoints(points: List<GpsPoint>): List<LiveGpsPointDto> = points.map { pt ->
        LiveGpsPointDto(
            latitude = pt.latitude,
            longitude = pt.longitude,
            altitude_meters = if (pt.hasAltitude) pt.altitude else null,
            accuracy_meters = pt.accuracyMeters,
            speed_mps = pt.speedMps,
            recorded_at = formatServerTimestamp(pt.timestamp)
        )
    }

    fun buildLiveBatchRequest(
        clientSessionId: String,
        action: String,
        sequenceNumber: Int,
        activityType: ActivityType,
        startTimeMillis: Long,
        metrics: LiveMetrics,
        unsentPoints: List<GpsPoint>,
        endedAtMillis: Long? = null,
        eventId: Int? = null
    ): ActivityLiveBatchRequest {
        return ActivityLiveBatchRequest(
            client_session_id = clientSessionId,
            action = action,
            sequence_number = sequenceNumber,
            activity_type = normalizeActivityTypeApi(activityType),
            distance_km = metrics.distanceMeters / 1000.0,
            duration_seconds = metrics.durationSeconds,
            current_speed_kmh = metrics.currentSpeedKmh.toDouble(),
            average_speed_kmh = metrics.averageSpeedKmh.toDouble(),
            current_pace = metrics.formattedPace,
            average_pace = metrics.formattedPace,
            source = "gps_estimate",
            device_provider = metrics.sourceDeviceName,
            average_heart_rate = metrics.heartRate,
            verified_steps = metrics.steps,
            calories_burned = metrics.calories,
            event_id = eventId,
            started_at = formatServerTimestamp(startTimeMillis),
            ended_at = endedAtMillis?.let { formatServerTimestamp(it) },
            points = mapPoints(unsentPoints)
        )
    }

    suspend fun sendOrQueueBatch(request: ActivityLiveBatchRequest): Boolean = withContext(Dispatchers.IO) {
        if (!SessionManager.isAuthenticated()) {
            WorkoutRepository.enqueuePendingBatch(request)
            return@withContext false
        }

        syncMutex.withLock {
            // Flush any older pending items first in FIFO order
            flushPendingLocked()

            try {
                val resp = api.sendLiveActivityBatch(request)
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success) {
                    if (request.action == "finish" && body.activity_id != null) {
                        WorkoutRepository.markWorkoutSynced(request.client_session_id, body.activity_id)
                    }
                    true
                } else {
                    // Do not re-queue permanent 422 plausibility rejections on finish
                    if (resp.code() != 422) {
                        WorkoutRepository.enqueuePendingBatch(request)
                    }
                    false
                }
            } catch (_: Exception) {
                WorkoutRepository.enqueuePendingBatch(request)
                false
            }
        }
    }

    suspend fun finalizeSession(
        session: WorkoutSession,
        finalSequenceNumber: Int,
        unsentPoints: List<GpsPoint>,
        eventId: Int? = null
    ): Boolean {
        val source = when {
            session.sourceType == "manual" -> "manual"
            session.wearableBrand == WearableBrand.PHONE_FALLBACK -> "gps_estimate"
            else -> "wearable_import"
        }
        val req = ActivityLiveBatchRequest(
            client_session_id = session.id,
            action = "finish",
            sequence_number = finalSequenceNumber,
            activity_type = normalizeActivityTypeApi(session.activityType),
            distance_km = session.distanceMeters / 1000.0,
            duration_seconds = session.durationSeconds,
            current_speed_kmh = 0.0,
            average_speed_kmh = session.averageSpeedKmh.toDouble(),
            current_pace = session.averagePaceFormatted,
            average_pace = session.averagePaceFormatted,
            source = source,
            device_provider = session.wearableBrand.displayName,
            average_heart_rate = session.averageHeartRate,
            verified_steps = session.steps,
            calories_burned = session.caloriesBurned,
            event_id = eventId,
            started_at = formatServerTimestamp(session.startTimeMillis),
            ended_at = formatServerTimestamp(session.endTimeMillis),
            points = mapPoints(unsentPoints)
        )
        return sendOrQueueBatch(req)
    }

    suspend fun flushPendingQueue(): Int = withContext(Dispatchers.IO) {
        if (!SessionManager.isAuthenticated()) return@withContext 0
        syncMutex.withLock {
            flushPendingLocked()
        }
    }

    private suspend fun flushPendingLocked(): Int {
        val queue = WorkoutRepository.getPendingBatches()
        if (queue.isEmpty()) return 0

        var flushed = 0
        for (item in queue) {
            try {
                val resp = api.sendLiveActivityBatch(item)
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success) {
                    WorkoutRepository.removePendingBatch(item.client_session_id, item.sequence_number, item.action)
                    if (item.action == "finish" && body.activity_id != null) {
                        WorkoutRepository.markWorkoutSynced(item.client_session_id, body.activity_id)
                    }
                    flushed++
                } else if (resp.code() == 422 || resp.code() == 400) {
                    // Drop invalid/unrecoverable payload so it doesn't block the queue forever
                    WorkoutRepository.removePendingBatch(item.client_session_id, item.sequence_number, item.action)
                } else {
                    break
                }
            } catch (_: Exception) {
                // Network unavailable; stop flushing and retry later
                break
            }
        }
        return flushed
    }
}
