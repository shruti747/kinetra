package com.kinetra.app.wearable

/**
 * Watch-first sensor source status for live workout tracking.
 */
enum class WatchSourceStatus {
    /** BLE link established; awaiting fresh valid watch telemetry before promoting to primary. */
    WATCH_CONNECTED,
    /** Fresh valid watch telemetry is actively streaming as primary source. */
    WATCH_PRIMARY,
    /** Watch disconnected or telemetry stale/unavailable; phone sensors active as fallback. */
    PHONE_FALLBACK,
    /** Watch link lost; automatic reconnection is in progress while phone fallback runs. */
    WATCH_RECONNECTING,
    /** Neither watch nor phone sensor can provide the requested metric. */
    SENSOR_UNAVAILABLE
}

/**
 * Snapshot of per-metric source attribution and live values for a workout.
 */
data class MetricSourceTelemetry(
    val status: WatchSourceStatus = WatchSourceStatus.PHONE_FALLBACK,
    val deviceName: String? = null,
    val bannerText: String = "Phone GPS & sensors active",
    val heartRateBpm: Int? = null,
    val heartRateSourceLabel: String = "Heart Rate Unavailable",
    val steps: Int = 0,
    val stepsSourceLabel: String = "Phone Step Sensor",
    val gpsSourceLabel: String = "Phone GPS",
    val distanceSourceLabel: String = "Phone GPS",
    val calories: Int = 0,
    val caloriesSourceLabel: String = "Estimated (MET)",
    val caloriesEstimated: Boolean = true,
    val lastWatchSampleMs: Long? = null
)

/**
 * Serializable baseline snapshot so an interrupted workout can recover step/source state
 * without double-counting across watch <-> phone transitions.
 */
data class SensorSourceSnapshot(
    val accumulatedSteps: Int = 0,
    val lastWatchCumulativeSteps: Int? = null,
    val lastPhoneSessionSteps: Int? = null,
    val watchStepsUsed: Boolean = false
)

/**
 * Central WATCH-FIRST, PHONE-FALLBACK coordinator for live KINETRA workouts.
 *
 * Rules:
 * - Never fabricates BPM or steps.
 * - Requires fresh valid watch measurements before promoting [WatchSourceStatus.WATCH_CONNECTED]
 *   or [WatchSourceStatus.WATCH_RECONNECTING] to [WatchSourceStatus.WATCH_PRIMARY].
 * - Marks heart rate as `Heart Rate Unavailable` (`null`) when disconnected or stale.
 * - Always uses Phone GPS for route, distance, pace, and speed (Fastrack Volt S1 has no GPS).
 * - Prevents duplicate step counting across watch <-> phone transitions via monotonic baselines.
 */
class SensorSourceCoordinator(
    private val hrStaleTimeoutMs: Long = DEFAULT_HR_STALE_TIMEOUT_MS,
    private val stepStaleTimeoutMs: Long = DEFAULT_STEP_STALE_TIMEOUT_MS
) {
    companion object {
        const val DEFAULT_HR_STALE_TIMEOUT_MS = 15_000L
        const val DEFAULT_STEP_STALE_TIMEOUT_MS = 20_000L
        const val MIN_VALID_BPM = 30
        const val MAX_VALID_BPM = 240
    }

    private var activeDeviceName: String? = null
    private var bleState: WearableConnectionState = WearableConnectionState.DISCONNECTED
    private var hasHadWatchTelemetryBefore: Boolean = false
    private var restoredNoticeUntilMs: Long = 0L

    private var latestWatchBpm: Int? = null
    private var lastWatchHrMs: Long? = null

    private var lastWatchStepMs: Long? = null
    private var lastWatchCalories: Int? = null
    private var lastWatchCaloriesMs: Long? = null

    private var accumulatedSteps: Int = 0
    private var lastWatchCumulativeSteps: Int? = null
    private var lastPhoneSessionSteps: Int? = null
    private var watchStepsUsed: Boolean = false
    private var phoneStepSensorAvailable: Boolean = true

    fun reset(deviceName: String? = null, initialConnectionState: WearableConnectionState = WearableConnectionState.DISCONNECTED) {
        activeDeviceName = deviceName
        bleState = initialConnectionState
        hasHadWatchTelemetryBefore = false
        restoredNoticeUntilMs = 0L
        latestWatchBpm = null
        lastWatchHrMs = null
        lastWatchStepMs = null
        lastWatchCalories = null
        lastWatchCaloriesMs = null
        accumulatedSteps = 0
        lastWatchCumulativeSteps = null
        lastPhoneSessionSteps = null
        watchStepsUsed = false
    }

    fun setPhoneStepSensorAvailable(available: Boolean) {
        phoneStepSensorAvailable = available
    }

    fun onWatchConnectionStateChanged(
        deviceName: String?,
        state: WearableConnectionState,
        nowMs: Long
    ) {
        if (!deviceName.isNullOrBlank()) {
            activeDeviceName = deviceName
        }
        bleState = state
        when (state) {
            WearableConnectionState.DISCONNECTED,
            WearableConnectionState.NOT_CONNECTED,
            WearableConnectionState.CONNECTION_FAILED,
            WearableConnectionState.RECONNECTING -> {
                // Clear stale live BPM immediately on disconnect; never hold old HR as live.
                latestWatchBpm = null
                lastWatchHrMs = null
                lastWatchStepMs = null
                lastWatchCumulativeSteps = null
                lastWatchCalories = null
                lastWatchCaloriesMs = null
                if (watchStepsUsed) {
                    // Force fresh phone baseline capture on next phone step sample to avoid double count.
                    lastPhoneSessionSteps = null
                }
            }
            WearableConnectionState.CONNECTED,
            WearableConnectionState.CONNECTING -> {
                // Do not promote to WATCH_PRIMARY yet; wait for a fresh valid measurement.
                val _unused = nowMs
            }
            else -> {
                latestWatchBpm = null
                lastWatchHrMs = null
                lastWatchStepMs = null
                lastWatchCumulativeSteps = null
                lastWatchCalories = null
                lastWatchCaloriesMs = null
            }
        }
    }

    fun onWatchHeartRateSample(bpm: Int, nowMs: Long) {
        if (bpm !in MIN_VALID_BPM..MAX_VALID_BPM) return
        if (bleState != WearableConnectionState.CONNECTED) return

        val wasDisconnectedOrFallback = !isWatchPrimary(nowMs) && hasHadWatchTelemetryBefore
        latestWatchBpm = bpm
        lastWatchHrMs = nowMs
        hasHadWatchTelemetryBefore = true
        if (wasDisconnectedOrFallback) {
            restoredNoticeUntilMs = nowMs + 6_000L
        }
    }

    fun onWatchStepSample(cumulativeSteps: Int, nowMs: Long) {
        if (cumulativeSteps < 0) return
        if (bleState != WearableConnectionState.CONNECTED) return

        val prev = lastWatchCumulativeSteps
        if (prev != null) {
            val delta = (cumulativeSteps - prev).coerceAtLeast(0)
            accumulatedSteps += delta
        }
        lastWatchCumulativeSteps = cumulativeSteps
        lastWatchStepMs = nowMs
        watchStepsUsed = true
        // Reset phone baseline so if watch drops later, phone resumes from delta=0 without overlap.
        lastPhoneSessionSteps = null
        hasHadWatchTelemetryBefore = true
    }

    fun onWatchCaloriesSample(calories: Int, nowMs: Long) {
        if (calories < 0) return
        if (bleState != WearableConnectionState.CONNECTED) return
        lastWatchCalories = calories
        lastWatchCaloriesMs = nowMs
    }

    fun onPhoneStepSample(phoneSessionSteps: Int, nowMs: Long) {
        if (phoneSessionSteps < 0) return
        if (isWatchStepsFresh(nowMs)) {
            // Watch steps are primary; only track phone baseline without adding to accumulatedSteps.
            lastPhoneSessionSteps = phoneSessionSteps
            return
        }

        val prev = lastPhoneSessionSteps
        if (prev != null) {
            val delta = (phoneSessionSteps - prev).coerceAtLeast(0)
            accumulatedSteps += delta
        } else if (!watchStepsUsed) {
            // Phone-only start from 0: include initial accumulated phone steps.
            accumulatedSteps += phoneSessionSteps
        }
        lastPhoneSessionSteps = phoneSessionSteps
    }

    fun isWatchHeartRateFresh(nowMs: Long): Boolean {
        val ts = lastWatchHrMs ?: return false
        return bleState == WearableConnectionState.CONNECTED &&
            latestWatchBpm != null &&
            (nowMs - ts) in 0..hrStaleTimeoutMs
    }

    fun isWatchStepsFresh(nowMs: Long): Boolean {
        val ts = lastWatchStepMs ?: return false
        return bleState == WearableConnectionState.CONNECTED &&
            (nowMs - ts) in 0..stepStaleTimeoutMs
    }

    fun isWatchPrimary(nowMs: Long): Boolean {
        return isWatchHeartRateFresh(nowMs) || isWatchStepsFresh(nowMs)
    }

    fun getTelemetry(
        estimatedCalories: Int,
        nowMs: Long
    ): MetricSourceTelemetry {
        val hrFresh = isWatchHeartRateFresh(nowMs)
        val stepsFresh = isWatchStepsFresh(nowMs)
        val calFresh = lastWatchCaloriesMs != null &&
            bleState == WearableConnectionState.CONNECTED &&
            (nowMs - (lastWatchCaloriesMs ?: 0L)) in 0..stepStaleTimeoutMs

        val status = when {
            hrFresh || stepsFresh -> WatchSourceStatus.WATCH_PRIMARY
            bleState == WearableConnectionState.RECONNECTING -> WatchSourceStatus.WATCH_RECONNECTING
            bleState == WearableConnectionState.CONNECTED -> WatchSourceStatus.WATCH_CONNECTED
            else -> WatchSourceStatus.PHONE_FALLBACK
        }

        val watchLabel = activeDeviceName?.takeIf { it.isNotBlank() } ?: "Fastrack Smart"
        val shortWatchLabel = if (watchLabel.contains("Fastrack", ignoreCase = true)) {
            "Fastrack Smart"
        } else {
            watchLabel
        }

        val bannerText = when {
            status == WatchSourceStatus.WATCH_PRIMARY && nowMs <= restoredNoticeUntilMs ->
                "$shortWatchLabel reconnected – Watch measurements restored"
            status == WatchSourceStatus.WATCH_PRIMARY ->
                "$watchLabel – Connected"
            status == WatchSourceStatus.WATCH_CONNECTED ->
                "$watchLabel – Connected (awaiting live sensor data)"
            status == WatchSourceStatus.WATCH_RECONNECTING ->
                "Watch disconnected – Phone fallback active (reconnecting…)"
            activeDeviceName != null ->
                "Watch disconnected – Phone fallback active"
            else ->
                "Phone GPS & sensors active"
        }

        val hrBpm = if (hrFresh) latestWatchBpm else null
        val hrSource = if (hrFresh) shortWatchLabel else "Heart Rate Unavailable"

        val stepsSource = when {
            stepsFresh -> shortWatchLabel
            phoneStepSensorAvailable -> "Phone Step Sensor"
            else -> "Steps Unavailable"
        }

        val useWatchCal = calFresh && lastWatchCalories != null
        val calValue = if (useWatchCal) lastWatchCalories!! else estimatedCalories.coerceAtLeast(0)
        val calSource = if (useWatchCal) shortWatchLabel else "Estimated (MET)"

        val latestSample = listOfNotNull(lastWatchHrMs, lastWatchStepMs, lastWatchCaloriesMs).maxOrNull()

        return MetricSourceTelemetry(
            status = status,
            deviceName = activeDeviceName,
            bannerText = bannerText,
            heartRateBpm = hrBpm,
            heartRateSourceLabel = hrSource,
            steps = accumulatedSteps,
            stepsSourceLabel = stepsSource,
            gpsSourceLabel = "Phone GPS",
            distanceSourceLabel = "Phone GPS",
            calories = calValue,
            caloriesSourceLabel = calSource,
            caloriesEstimated = !useWatchCal,
            lastWatchSampleMs = latestSample
        )
    }

    fun exportSnapshot(): SensorSourceSnapshot {
        return SensorSourceSnapshot(
            accumulatedSteps = accumulatedSteps,
            lastWatchCumulativeSteps = lastWatchCumulativeSteps,
            lastPhoneSessionSteps = lastPhoneSessionSteps,
            watchStepsUsed = watchStepsUsed
        )
    }

    fun restoreSnapshot(snapshot: SensorSourceSnapshot) {
        accumulatedSteps = snapshot.accumulatedSteps.coerceAtLeast(0)
        lastWatchCumulativeSteps = snapshot.lastWatchCumulativeSteps
        lastPhoneSessionSteps = snapshot.lastPhoneSessionSteps
        watchStepsUsed = snapshot.watchStepsUsed
    }
}
