package com.kinetra.app.tracking.hydration

/**
 * Pure-Kotlin state machine evaluating hydration drink-break thresholds against active
 * workout elapsed time and accepted GPS distance.
 *
 * Designed with zero Android framework dependencies so every rule is deterministically
 * testable on the JVM.
 */
class HydrationReminderEngine(
    private val cooldownActiveSeconds: Long = HydrationIntervalPresets.MIN_COOLDOWN_ACTIVE_SECONDS
) {
    private var preference: HydrationSportPreference = HydrationSportPreference(enabled = false)
    private var nextTimeTriggerSeconds: Long? = null
    private var nextDistanceTriggerMeters: Double? = null
    private var snoozeTriggerActiveSeconds: Long? = null
    private var lastTriggeredActiveSeconds: Long? = null
    private var triggerCount: Int = 0

    fun startSession(pref: HydrationSportPreference) {
        preference = pref
        snoozeTriggerActiveSeconds = null
        lastTriggeredActiveSeconds = null
        triggerCount = 0

        if (!pref.enabled) {
            nextTimeTriggerSeconds = null
            nextDistanceTriggerMeters = null
            return
        }

        nextTimeTriggerSeconds = if (pref.mode == HydrationReminderMode.TIME || pref.mode == HydrationReminderMode.BOTH) {
            pref.timeIntervalSeconds
        } else {
            null
        }

        nextDistanceTriggerMeters = if (pref.mode == HydrationReminderMode.DISTANCE || pref.mode == HydrationReminderMode.BOTH) {
            pref.distanceIntervalMeters
        } else {
            null
        }
    }

    fun stopOrDiscard() {
        preference = HydrationSportPreference(enabled = false)
        nextTimeTriggerSeconds = null
        nextDistanceTriggerMeters = null
        snoozeTriggerActiveSeconds = null
        lastTriggeredActiveSeconds = null
        triggerCount = 0
    }

    fun acknowledge() {
        snoozeTriggerActiveSeconds = null
    }

    fun snooze(
        currentActiveSeconds: Long,
        snoozeDurationSeconds: Long = HydrationIntervalPresets.SNOOZE_DURATION_SECONDS
    ) {
        if (!preference.enabled) return
        val safeSnooze = snoozeDurationSeconds.coerceAtLeast(1L)
        snoozeTriggerActiveSeconds = currentActiveSeconds.coerceAtLeast(0L) + safeSnooze
    }

    /**
     * Evaluates whether a hydration reminder should trigger for the current active state.
     * Never triggers when disabled or paused (`isTracking == false`).
     */
    fun evaluate(
        activeSeconds: Long,
        distanceMeters: Double,
        isTracking: Boolean
    ): HydrationTriggerEvent? {
        if (!preference.enabled || !isTracking) return null

        val safeActiveSeconds = activeSeconds.coerceAtLeast(0L)
        val safeDistanceMeters = distanceMeters.coerceAtLeast(0.0)

        val snoozeTarget = snoozeTriggerActiveSeconds
        if (snoozeTarget != null && safeActiveSeconds >= snoozeTarget) {
            snoozeTriggerActiveSeconds = null
            lastTriggeredActiveSeconds = safeActiveSeconds
            triggerCount += 1

            // Ensure regular time/distance thresholds stay strictly ahead of current progress
            advanceTimeThresholdPast(safeActiveSeconds)
            advanceDistanceThresholdPast(safeDistanceMeters)

            return HydrationTriggerEvent(
                reason = HydrationTriggerReason.SNOOZE,
                activeSecondsAtTrigger = safeActiveSeconds,
                distanceMetersAtTrigger = safeDistanceMeters,
                message = "Snooze complete — time for a drink break!"
            )
        }

        val timeTarget = nextTimeTriggerSeconds
        val distTarget = nextDistanceTriggerMeters
        val timeReached = timeTarget != null && safeActiveSeconds >= timeTarget
        val distReached = distTarget != null && safeDistanceMeters >= distTarget

        if (!timeReached && !distReached) return null

        // Check cooldown so Both-mode triggers close together do not spam duplicate notifications
        val lastTrigger = lastTriggeredActiveSeconds
        val withinCooldown = lastTrigger != null && (safeActiveSeconds - lastTrigger) < cooldownActiveSeconds

        if (timeReached) {
            advanceTimeThresholdPast(safeActiveSeconds)
        }
        if (distReached) {
            advanceDistanceThresholdPast(safeDistanceMeters)
        }

        if (withinCooldown) {
            return null
        }

        lastTriggeredActiveSeconds = safeActiveSeconds
        triggerCount += 1

        val reason = when {
            timeReached && distReached -> HydrationTriggerReason.BOTH
            timeReached -> HydrationTriggerReason.TIME
            else -> HydrationTriggerReason.DISTANCE
        }

        val message = when (reason) {
            HydrationTriggerReason.TIME ->
                "Time for a drink break! You've completed your ${preference.timeIntervalMinutes}-minute activity interval."
            HydrationTriggerReason.DISTANCE ->
                "Time for a drink break! You've reached ${HydrationSportPreference.formatKm(safeDistanceMeters / 1000.0)} km."
            HydrationTriggerReason.BOTH ->
                "Time for a drink break! You've hit your ${preference.timeIntervalMinutes}-min and ${HydrationSportPreference.formatKm(safeDistanceMeters / 1000.0)} km interval."
            HydrationTriggerReason.SNOOZE ->
                "Snooze complete — time for a drink break!"
        }

        return HydrationTriggerEvent(
            reason = reason,
            activeSecondsAtTrigger = safeActiveSeconds,
            distanceMetersAtTrigger = safeDistanceMeters,
            message = message
        )
    }

    private fun advanceTimeThresholdPast(activeSeconds: Long) {
        if (nextTimeTriggerSeconds == null) return
        val interval = preference.timeIntervalSeconds
        nextTimeTriggerSeconds = activeSeconds + interval
    }

    private fun advanceDistanceThresholdPast(distanceMeters: Double) {
        if (nextDistanceTriggerMeters == null) return
        val interval = preference.distanceIntervalMeters
        val completedSteps = (distanceMeters / interval).toInt() + 1
        nextDistanceTriggerMeters = completedSteps * interval
    }

    fun getProgressStatus(
        activeSeconds: Long,
        distanceMeters: Double,
        isPaused: Boolean
    ): HydrationProgressStatus {
        if (!preference.enabled) {
            return HydrationProgressStatus(isEnabled = false, isPaused = isPaused)
        }

        val safeActiveSeconds = activeSeconds.coerceAtLeast(0L)
        val safeDistanceMeters = distanceMeters.coerceAtLeast(0.0)

        val snoozeTarget = snoozeTriggerActiveSeconds
        val remainingTime = if (snoozeTarget != null) {
            (snoozeTarget - safeActiveSeconds).coerceAtLeast(1L)
        } else {
            nextTimeTriggerSeconds?.let { (it - safeActiveSeconds).coerceAtLeast(1L) }
        }

        val remainingDist = nextDistanceTriggerMeters?.let { (it - safeDistanceMeters).coerceAtLeast(0.0) }

        return HydrationProgressStatus(
            isEnabled = true,
            mode = preference.mode,
            isPaused = isPaused,
            isSnoozed = snoozeTarget != null,
            remainingTimeSeconds = remainingTime,
            nextDistanceTargetMeters = nextDistanceTriggerMeters,
            remainingDistanceMeters = remainingDist,
            triggerCount = triggerCount
        )
    }

    fun exportSnapshot(): HydrationSessionSnapshot = HydrationSessionSnapshot(
        preference = preference,
        nextTimeTriggerSeconds = nextTimeTriggerSeconds,
        nextDistanceTriggerMeters = nextDistanceTriggerMeters,
        snoozeTriggerActiveSeconds = snoozeTriggerActiveSeconds,
        lastTriggeredActiveSeconds = lastTriggeredActiveSeconds,
        triggerCount = triggerCount
    )

    fun restoreSnapshot(snapshot: HydrationSessionSnapshot) {
        preference = snapshot.preference
        nextTimeTriggerSeconds = snapshot.nextTimeTriggerSeconds
        nextDistanceTriggerMeters = snapshot.nextDistanceTriggerMeters
        snoozeTriggerActiveSeconds = snapshot.snoozeTriggerActiveSeconds
        lastTriggeredActiveSeconds = snapshot.lastTriggeredActiveSeconds
        triggerCount = snapshot.triggerCount
    }
}
