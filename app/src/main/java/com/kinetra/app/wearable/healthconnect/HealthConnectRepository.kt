package com.kinetra.app.wearable.healthconnect

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.gson.Gson
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.repository.WorkoutRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Local-only repository managing Android Health Connect permission state, source discovery,
 * and deduplicated workout synchronization per authenticated KINETRA user.
 *
 * Strictly privacy-preserving: Health Connect records are stored ONLY on-device and are
 * never automatically uploaded to the PHP/MySQL backend.
 */
object HealthConnectRepository {

    private const val PREFS_NAME = "kinetra_health_connect_prefs"
    private const val KEY_SYNC_PREFIX = "hc_sync_state_user_"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null
    private var activeUserId: Int = -1

    private val _status = MutableStateFlow<HealthConnectStatus?>(null)
    val status: StateFlow<HealthConnectStatus?> = _status.asStateFlow()

    private val _syncState = MutableStateFlow(HealthConnectSyncState())
    val syncState: StateFlow<HealthConnectSyncState> = _syncState.asStateFlow()

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        setActiveUser(SessionManager.getCurrentUserId())
        _status.value = HealthConnectManager.checkStatus(context)
    }

    fun setActiveUser(userId: Int) {
        activeUserId = userId
        if (userId <= 0) {
            _syncState.value = HealthConnectSyncState()
            return
        }
        loadForUser(userId)
    }

    fun clearActiveUserCache() {
        activeUserId = -1
        _syncState.value = HealthConnectSyncState()
    }

    private fun loadForUser(userId: Int) {
        val raw = prefs?.getString("$KEY_SYNC_PREFIX$userId", null)
        if (!raw.isNullOrBlank()) {
            try {
                val restored = gson.fromJson(raw, HealthConnectSyncState::class.java)
                if (restored != null) {
                    _syncState.value = restored.copy(isSyncing = false)
                    return
                }
            } catch (_: Exception) { }
        }
        _syncState.value = HealthConnectSyncState()
    }

    private fun persistForActiveUser(state: HealthConnectSyncState) {
        val uid = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        if (uid <= 0) return
        val sanitized = state.copy(isSyncing = false)
        prefs?.edit()?.putString("$KEY_SYNC_PREFIX$uid", gson.toJson(sanitized))?.apply()
    }

    suspend fun refreshStatus(context: Context): HealthConnectStatus {
        val checked = HealthConnectManager.checkPermissionsStatus(context)
        _status.value = checked
        return checked
    }

    suspend fun syncIfNeeded(context: Context, maxAgeMs: Long = 120_000L) {
        val checked = refreshStatus(context)
        if (!checked.isAvailable || checked.grantedPermissions.isEmpty()) return
        val lastSynced = _syncState.value.lastSyncedAtMillis ?: 0L
        val age = System.currentTimeMillis() - lastSynced
        if (lastSynced == 0L || age >= maxAgeMs || _syncState.value.weeklySteps.isEmpty()) {
            syncNow(context)
        }
    }

    suspend fun handlePermissionResult(context: Context, grantedResult: Set<String>) {
        val checked = refreshStatus(context)
        if (grantedResult.isEmpty() && !checked.hasAllPermissions && checked.grantedPermissions.isEmpty()) {
            _syncState.update {
                it.copy(
                    lastSyncHadError = false,
                    lastSyncMessage = "Health Connect permissions were not granted. Phone GPS tracking continues normally."
                )
            }
        } else if (checked.grantedPermissions.isNotEmpty()) {
            syncNow(context)
        }
    }

    suspend fun syncNow(context: Context): HealthConnectSyncState {
        if (_syncState.value.isSyncing) return _syncState.value

        _syncState.update { it.copy(isSyncing = true, lastSyncHadError = false) }
        val checked = refreshStatus(context)

        if (!checked.isAvailable) {
            val next = _syncState.value.copy(
                isSyncing = false,
                lastSyncHadError = true,
                lastSyncMessage = checked.statusMessage
            )
            _syncState.value = next
            return next
        }

        val grantedSet = checked.grantedPermissions.toSet()
        if (grantedSet.isEmpty()) {
            val next = _syncState.value.copy(
                isSyncing = false,
                lastSyncHadError = true,
                lastSyncMessage = "Permissions not granted. Tap Connect Health Connect to authorize read access."
            )
            _syncState.value = next
            return next
        }

        return withContext(Dispatchers.IO) {
            try {
                val payload = HealthConnectManager.readFitnessData(context, grantedSet)
                val mergeResult = WorkoutRepository.applyHealthConnectImports(payload.importedWorkouts)

                // Preserve previously known imported workouts + update/add latest read records without duplication
                val combinedImports = buildMap<String, ImportedHealthConnectWorkout> {
                    _syncState.value.importedWorkouts.forEach { put(it.externalRecordId, it) }
                    mergeResult.updatedImportedWorkouts.forEach { put(it.externalRecordId, it) }
                }.values.sortedByDescending { it.startTimeMillis }

                val warningSuffix = if (payload.queryWarnings.isNotEmpty()) {
                    " Warnings: ${payload.queryWarnings.joinToString("; ")}"
                } else ""

                val anyCoreDataRead = payload.todayStepsTotal != null ||
                    payload.latestHeartRateBpm != null ||
                    payload.importedWorkouts.isNotEmpty() ||
                    payload.totalRecordsScanned > 0

                if (!anyCoreDataRead && payload.queryWarnings.isNotEmpty()) {
                    val errMsg = payload.queryWarnings.joinToString(" · ")
                    val errState = _syncState.value.copy(
                        isSyncing = false,
                        lastSyncHadError = true,
                        lastSyncMessage = errMsg
                    )
                    _syncState.value = errState
                    return@withContext errState
                }

                val summaryMessage = when {
                    payload.totalRecordsScanned == 0 && payload.todayStepsTotal == null ->
                        "Connected to Health Connect, but no fitness records were found in the last 30 days. Sync your Fastrack Volt S1 in Fastrack Smart World first.$warningSuffix"
                    payload.importedWorkouts.isEmpty() -> {
                        val stepsNote = payload.todayStepsTotal?.let { " Steps today: $it." } ?: ""
                        val hrNote = payload.latestHeartRateBpm?.let { " Latest HR: $it bpm (${payload.latestHeartRateSource})." } ?: ""
                        "Synced Health Connect.$stepsNote$hrNote$warningSuffix".trim()
                    }
                    mergeResult.newlyAddedCount == 0 && mergeResult.enrichedExistingCount == 0 && mergeResult.skippedDuplicatesCount > 0 ->
                        "Synced cleanly. All ${mergeResult.skippedDuplicatesCount} workout session(s) were already imported (duplicates prevented).$warningSuffix"
                    else -> buildString {
                        append("Sync complete: ")
                        val parts = mutableListOf<String>()
                        if (mergeResult.newlyAddedCount > 0) parts.add("${mergeResult.newlyAddedCount} imported")
                        if (mergeResult.enrichedExistingCount > 0) parts.add("${mergeResult.enrichedExistingCount} phone workout(s) enriched")
                        if (mergeResult.skippedDuplicatesCount > 0) parts.add("${mergeResult.skippedDuplicatesCount} duplicate(s) skipped")
                        append(parts.joinToString(" · "))
                        append(warningSuffix)
                    }
                }

                val nowMs = System.currentTimeMillis()
                val updatedState = HealthConnectSyncState(
                    isSyncing = false,
                    lastSyncedAtMillis = nowMs,
                    lastSyncMessage = summaryMessage,
                    lastSyncHadError = false,
                    importedWorkouts = combinedImports,
                    detectedSources = payload.detectedSources,
                    totalRecordsScanned = payload.totalRecordsScanned,
                    lastImportedCount = mergeResult.newlyAddedCount,
                    lastEnrichedCount = mergeResult.enrichedExistingCount,
                    lastSkippedDuplicatesCount = mergeResult.skippedDuplicatesCount,
                    latestHeartRateBpm = payload.latestHeartRateBpm,
                    latestHeartRateSource = payload.latestHeartRateSource,
                    latestHeartRateTimeMillis = payload.latestHeartRateTimeMillis,
                    todayStepsTotal = payload.todayStepsTotal,
                    todayStepsSource = payload.todayStepsSource,
                    todayDistanceMeters = payload.todayDistanceMeters,
                    todayDistanceSource = payload.todayDistanceSource,
                    recentStepsTotal = payload.recentStepsTotal,
                    recentStepsSource = payload.recentStepsSource,
                    weeklySteps = payload.weeklySteps
                )
                _syncState.value = updatedState
                persistForActiveUser(updatedState)
                updatedState
            } catch (sec: SecurityException) {
                Log.e("KinetraHealthConnect", "Health Connect permission denied during syncNow", sec)
                val errState = _syncState.value.copy(
                    isSyncing = false,
                    lastSyncHadError = true,
                    lastSyncMessage = sec.message ?: "Health Connect read permission denied."
                )
                _syncState.value = errState
                errState
            } catch (e: Exception) {
                Log.e("KinetraHealthConnect", "Health Connect syncNow failed", e)
                val errState = _syncState.value.copy(
                    isSyncing = false,
                    lastSyncHadError = true,
                    lastSyncMessage = e.localizedMessage ?: "Failed to read Health Connect data."
                )
                _syncState.value = errState
                errState
            }
        }
    }
}
