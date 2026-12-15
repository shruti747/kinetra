package com.kinetra.app.tracking.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kinetra.app.community.model.ActivityLiveBatchRequest
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.hydration.HydrationSessionSnapshot
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.TrackingState
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncEngine
import com.kinetra.app.wearable.healthconnect.ImportedHealthConnectWorkout
import com.kinetra.app.wearable.healthconnect.WorkoutMergeResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveTrackingSnapshot(
    val clientSessionId: String,
    val activityType: ActivityType,
    val trackingState: TrackingState,
    val startTimeMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double,
    val routePoints: List<GpsPoint>,
    val nextSequenceNumber: Int,
    val lastSyncedPointIndex: Int,
    val hydrationSnapshot: HydrationSessionSnapshot? = null,
    val sensorSourceSnapshot: com.kinetra.app.wearable.SensorSourceSnapshot? = null
)

/**
 * Local persistent repository for workout records, active session recovery, and offline sync queue,
 * strictly scoped per authenticated user ID.
 *
 * - Each authenticated user gets their own local history key (`saved_workouts_user_<id>`).
 * - Logging out clears only in-memory state without deleting persisted per-user records.
 * - Switching accounts loads only that account's own workout history.
 */
object WorkoutRepository {

    private const val PREFS_NAME = "kinetra_workouts_prefs"
    private const val KEY_PREFIX_USER_WORKOUTS = "saved_workouts_user_"
    private const val KEY_PREFIX_ACTIVE_SESSION = "active_tracking_user_"
    private const val KEY_PREFIX_PENDING_QUEUE = "pending_sync_queue_user_"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null
    private var activeUserId: Int = -1

    private val _workouts = MutableStateFlow<List<WorkoutSession>>(emptyList())
    val workouts: StateFlow<List<WorkoutSession>> = _workouts.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentId = SessionManager.getCurrentUserId()
        setActiveUser(currentId)
    }

    fun setActiveUser(userId: Int) {
        activeUserId = userId
        if (userId <= 0) {
            _workouts.value = emptyList()
            _pendingSyncCount.value = 0
            return
        }
        loadWorkoutsForUser(userId)
        _pendingSyncCount.value = getPendingBatches().size
    }

    fun clearActiveUserCache() {
        activeUserId = -1
        _workouts.value = emptyList()
        _pendingSyncCount.value = 0
    }

    private fun loadWorkoutsForUser(userId: Int) {
        val json = prefs?.getString("$KEY_PREFIX_USER_WORKOUTS$userId", null)
        _workouts.value = parseWorkoutsJson(json)
    }

    internal fun parseWorkoutsJson(json: String?): List<WorkoutSession> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<WorkoutSession?>?>() {}.type
            val list: List<WorkoutSession?>? = gson.fromJson(json, type)
            list.orEmpty().filterNotNull().map(::sanitizeWorkoutSession)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("USELESS_ELVIS")
    internal fun sanitizeWorkoutSession(raw: WorkoutSession): WorkoutSession {
        val safeId = (raw.id as String?)?.takeIf { it.isNotBlank() } ?: "wk_${raw.startTimeMillis}"
        val safeActivity = (raw.activityType as ActivityType?) ?: ActivityType.GENERAL_WORKOUT
        val safeBrand = (raw.wearableBrand as com.kinetra.app.wearable.WearableBrand?)
            ?: com.kinetra.app.wearable.WearableBrand.PHONE_FALLBACK
        val safePace = (raw.averagePaceFormatted as String?)?.takeIf { it.isNotBlank() } ?: "--'--\""
        val safeRoute = (raw.routeCoordinates as List<GpsPoint>?) ?: emptyList()
        val safeSource = (raw.sourceType as String?)?.takeIf { it.isNotBlank() } ?: "gps_estimate"
        return raw.copy(
            id = safeId,
            activityType = safeActivity,
            startTimeMillis = raw.startTimeMillis.coerceAtLeast(0L),
            endTimeMillis = raw.endTimeMillis.coerceAtLeast(0L),
            durationSeconds = raw.durationSeconds.coerceAtLeast(0L),
            distanceMeters = raw.distanceMeters.takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0,
            averageSpeedKmh = raw.averageSpeedKmh.takeIf { !it.isNaN() && it >= 0f } ?: 0f,
            averagePaceFormatted = safePace,
            caloriesBurned = raw.caloriesBurned.coerceAtLeast(0),
            routeCoordinates = safeRoute,
            wearableBrand = safeBrand,
            sourceType = safeSource
        )
    }

    fun saveWorkout(session: WorkoutSession) {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return

        val existing = _workouts.value.filterNot { it.id == session.id }
        val updated = listOf(session) + existing
        _workouts.value = updated
        saveToPrefs(userId, updated)
    }

    /**
     * Merges Health Connect imported workouts into local per-user workout history cleanly:
     * prevents duplicate imports, enriches overlapping Phone-GPS sessions locally, and
     * never pushes imported health data to the backend.
     */
    fun applyHealthConnectImports(importedSessions: List<ImportedHealthConnectWorkout>): WorkoutMergeResult {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        val result = HealthConnectSyncEngine.mergeIntoLocalWorkouts(importedSessions, _workouts.value)
        if (userId > 0 && (result.newlyAddedCount > 0 || result.enrichedExistingCount > 0)) {
            _workouts.value = result.mergedWorkouts
            saveToPrefs(userId, result.mergedWorkouts)
        }
        return result
    }

    fun markWorkoutSynced(sessionId: String, backendActivityId: Int?) {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return

        val updated = _workouts.value.map {
            if (it.id == sessionId) {
                it.copy(isSyncedToBackend = true, backendActivityId = backendActivityId)
            } else {
                it
            }
        }
        _workouts.value = updated
        saveToPrefs(userId, updated)
    }

    private fun saveToPrefs(userId: Int, list: List<WorkoutSession>) {
        val json = gson.toJson(list)
        prefs?.edit()?.putString("$KEY_PREFIX_USER_WORKOUTS$userId", json)?.apply()
    }

    fun saveActiveSnapshot(snapshot: ActiveTrackingSnapshot) {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return
        prefs?.edit()?.putString("$KEY_PREFIX_ACTIVE_SESSION$userId", gson.toJson(snapshot))?.apply()
    }

    fun getActiveSnapshot(): ActiveTrackingSnapshot? {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return null
        val raw = prefs?.getString("$KEY_PREFIX_ACTIVE_SESSION$userId", null) ?: return null
        return try {
            gson.fromJson(raw, ActiveTrackingSnapshot::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun clearActiveSnapshot() {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return
        prefs?.edit()?.remove("$KEY_PREFIX_ACTIVE_SESSION$userId")?.apply()
    }

    @Synchronized
    fun enqueuePendingBatch(request: ActivityLiveBatchRequest) {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return
        val current = getPendingBatches().toMutableList()
        val duplicate = current.any {
            it.client_session_id == request.client_session_id &&
                it.sequence_number == request.sequence_number &&
                it.action == request.action
        }
        if (!duplicate) {
            current.add(request)
            // Cap queue to 200 items to bound local storage
            val bounded = if (current.size > 200) current.takeLast(200) else current
            savePendingQueue(userId, bounded)
        }
    }

    @Synchronized
    fun getPendingBatches(): List<ActivityLiveBatchRequest> {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return emptyList()
        val raw = prefs?.getString("$KEY_PREFIX_PENDING_QUEUE$userId", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ActivityLiveBatchRequest>>() {}.type
            gson.fromJson<List<ActivityLiveBatchRequest>>(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun removePendingBatch(clientSessionId: String, sequenceNumber: Int, action: String) {
        val userId = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (userId <= 0) return
        val updated = getPendingBatches().filterNot {
            it.client_session_id == clientSessionId &&
                it.sequence_number == sequenceNumber &&
                it.action == action
        }
        savePendingQueue(userId, updated)
    }

    private fun savePendingQueue(userId: Int, queue: List<ActivityLiveBatchRequest>) {
        prefs?.edit()?.putString("$KEY_PREFIX_PENDING_QUEUE$userId", gson.toJson(queue))?.apply()
        _pendingSyncCount.value = queue.size
    }
}
