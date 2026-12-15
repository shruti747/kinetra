package com.kinetra.app.tracking.hydration

import com.kinetra.app.tracking.model.ActivityType
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class HydrationReminderEngineTest {

    private lateinit var engine: HydrationReminderEngine

    @Before
    fun setUp() {
        HydrationPreferencesManager.resetForTesting()
        engine = HydrationReminderEngine()
    }

    @Test
    fun `1 time-based reminder triggers at interval and restarts next interval`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 15
            )
        )

        assertNull(engine.evaluate(activeSeconds = 899, distanceMeters = 0.0, isTracking = true))

        val first = engine.evaluate(activeSeconds = 900, distanceMeters = 1200.0, isTracking = true)
        assertNotNull(first)
        assertEquals(HydrationTriggerReason.TIME, first?.reason)

        // Next interval should be 900 + 900 = 1800s
        assertNull(engine.evaluate(activeSeconds = 1799, distanceMeters = 2400.0, isTracking = true))
        val second = engine.evaluate(activeSeconds = 1800, distanceMeters = 2500.0, isTracking = true)
        assertNotNull(second)
        assertEquals(HydrationTriggerReason.TIME, second?.reason)
    }

    @Test
    fun `2 distance-based reminder triggers at 2km 4km and 6km`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.DISTANCE,
                distanceIntervalKm = 2.0
            )
        )

        assertNull(engine.evaluate(activeSeconds = 600, distanceMeters = 1999.0, isTracking = true))

        val first = engine.evaluate(activeSeconds = 610, distanceMeters = 2000.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, first?.reason)

        assertNull(engine.evaluate(activeSeconds = 1200, distanceMeters = 3999.0, isTracking = true))
        val second = engine.evaluate(activeSeconds = 1210, distanceMeters = 4000.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, second?.reason)

        val third = engine.evaluate(activeSeconds = 1850, distanceMeters = 6020.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, third?.reason)
    }

    @Test
    fun `3 both modes operate independently and respect cooldown`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.BOTH,
                timeIntervalMinutes = 10,
                distanceIntervalKm = 2.0
            )
        )

        // Time reaches 10 min (600s) first at 1.85 km
        val timeEvent = engine.evaluate(activeSeconds = 600, distanceMeters = 1850.0, isTracking = true)
        assertEquals(HydrationTriggerReason.TIME, timeEvent?.reason)

        // Distance reaches 2.0 km only 20s later -> within 60s cooldown, should not spam a second notification
        val suppressedClose = engine.evaluate(activeSeconds = 620, distanceMeters = 2005.0, isTracking = true)
        assertNull(suppressedClose)

        // Next distance threshold should still advance to 4.0 km and fire independently
        val distEvent = engine.evaluate(activeSeconds = 1050, distanceMeters = 4000.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, distEvent?.reason)
    }

    @Test
    fun `4 no reminders trigger before configured interval`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.BOTH,
                timeIntervalMinutes = 20,
                distanceIntervalKm = 3.0
            )
        )

        for (sec in 0L..1199L step 60L) {
            assertNull(engine.evaluate(activeSeconds = sec, distanceMeters = 2950.0, isTracking = true))
        }
    }

    @Test
    fun `5 pause prevents triggers and resume continues from accumulated progress`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 10
            )
        )

        assertNull(engine.evaluate(activeSeconds = 590, distanceMeters = 900.0, isTracking = true))
        // Paused at 600s+: must never trigger while paused
        assertNull(engine.evaluate(activeSeconds = 600, distanceMeters = 900.0, isTracking = false))
        assertNull(engine.evaluate(activeSeconds = 610, distanceMeters = 2000.0, isTracking = false))

        val pausedStatus = engine.getProgressStatus(activeSeconds = 590, distanceMeters = 900.0, isPaused = true)
        assertTrue(pausedStatus.isPaused)
        assertTrue(pausedStatus.formatNextReminderText()?.contains("Paused") == true)

        // Resumed at 600s -> triggers cleanly
        val resumed = engine.evaluate(activeSeconds = 600, distanceMeters = 900.0, isTracking = true)
        assertEquals(HydrationTriggerReason.TIME, resumed?.reason)
    }

    @Test
    fun `6 accurate distance threshold handling when GPS step crosses boundary`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.DISTANCE,
                distanceIntervalKm = 1.0
            )
        )

        // Crosses 1000m at 1035m -> next threshold must be 2000m
        val first = engine.evaluate(activeSeconds = 300, distanceMeters = 1035.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, first?.reason)

        val status = engine.getProgressStatus(activeSeconds = 305, distanceMeters = 1035.0, isPaused = false)
        assertEquals(2000.0, status.nextDistanceTargetMeters ?: 0.0, 0.01)
    }

    @Test
    fun `7 no duplicate reminders on repeated GPS ticks`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.DISTANCE,
                distanceIntervalKm = 2.0
            )
        )

        val first = engine.evaluate(activeSeconds = 600, distanceMeters = 2000.0, isTracking = true)
        assertNotNull(first)
        assertNull(engine.evaluate(activeSeconds = 601, distanceMeters = 2002.0, isTracking = true))
        assertNull(engine.evaluate(activeSeconds = 602, distanceMeters = 2005.0, isTracking = true))
        assertNull(engine.evaluate(activeSeconds = 603, distanceMeters = 2010.0, isTracking = true))
    }

    @Test
    fun `8 snooze functionality schedules 5-minute active-time reminder`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 15
            )
        )

        val first = engine.evaluate(activeSeconds = 900, distanceMeters = 1500.0, isTracking = true)
        assertNotNull(first)

        engine.snooze(currentActiveSeconds = 900, snoozeDurationSeconds = 300)
        assertNull(engine.evaluate(activeSeconds = 1199, distanceMeters = 1900.0, isTracking = true))

        // Snooze must not fire while paused
        assertNull(engine.evaluate(activeSeconds = 1200, distanceMeters = 1900.0, isTracking = false))

        // Fires once tracking resumes at 1200s
        val snoozed = engine.evaluate(activeSeconds = 1200, distanceMeters = 1900.0, isTracking = true)
        assertEquals(HydrationTriggerReason.SNOOZE, snoozed?.reason)
    }

    @Test
    fun `9 activity completion cancels pending reminders`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.TIME,
                timeIntervalMinutes = 10
            )
        )
        engine.snooze(currentActiveSeconds = 300)
        engine.stopOrDiscard()

        assertFalse(engine.getProgressStatus(activeSeconds = 600, distanceMeters = 2000.0, isPaused = false).isEnabled)
        assertNull(engine.evaluate(activeSeconds = 600, distanceMeters = 2000.0, isTracking = true))
    }

    @Test
    fun `10 activity discard cancels pending schedule so new session starts clean`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.DISTANCE,
                distanceIntervalKm = 1.0
            )
        )
        assertNotNull(engine.evaluate(activeSeconds = 300, distanceMeters = 1000.0, isTracking = true))
        engine.discardAndVerifyCleanRestart()
    }

    private fun HydrationReminderEngine.discardAndVerifyCleanRestart() {
        stopOrDiscard()
        startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.DISTANCE,
                distanceIntervalKm = 3.0
            )
        )
        // Must not trigger at 2.0 km from old session
        assertNull(evaluate(activeSeconds = 500, distanceMeters = 2000.0, isTracking = true))
        val newTrigger = evaluate(activeSeconds = 750, distanceMeters = 3000.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, newTrigger?.reason)
    }

    @Test
    fun `11 reminder state recovers after process interruption snapshot`() {
        engine.startSession(
            HydrationSportPreference(
                enabled = true,
                mode = HydrationReminderMode.BOTH,
                timeIntervalMinutes = 15,
                distanceIntervalKm = 2.0
            )
        )
        assertNotNull(engine.evaluate(activeSeconds = 900, distanceMeters = 1500.0, isTracking = true))
        val snapshot = engine.exportSnapshot()

        val recoveredEngine = HydrationReminderEngine()
        recoveredEngine.restoreSnapshot(snapshot)

        val status = recoveredEngine.getProgressStatus(activeSeconds = 910, distanceMeters = 1550.0, isPaused = false)
        assertTrue(status.isEnabled)
        assertEquals(2000.0, status.nextDistanceTargetMeters ?: 0.0, 0.01)
        assertEquals(1, status.triggerCount)

        val distAfterRecovery = recoveredEngine.evaluate(activeSeconds = 1100, distanceMeters = 2010.0, isTracking = true)
        assertEquals(HydrationTriggerReason.DISTANCE, distAfterRecovery?.reason)
    }

    @Test
    fun `12 different saved preferences per sport and custom validation`() {
        HydrationPreferencesManager.updatePreference(
            ActivityType.WALKING,
            HydrationSportPreference(enabled = true, mode = HydrationReminderMode.TIME, timeIntervalMinutes = 25)
        )
        HydrationPreferencesManager.updatePreference(
            ActivityType.RUNNING,
            HydrationSportPreference(enabled = true, mode = HydrationReminderMode.DISTANCE, distanceIntervalKm = 3.5)
        )
        HydrationPreferencesManager.updatePreference(
            ActivityType.CYCLING,
            HydrationSportPreference(enabled = false, mode = HydrationReminderMode.BOTH, timeIntervalMinutes = 15, distanceIntervalKm = 5.0)
        )

        val walk = HydrationPreferencesManager.getPreference(ActivityType.WALKING)
        val run = HydrationPreferencesManager.getPreference(ActivityType.RUNNING)
        val cycle = HydrationPreferencesManager.getPreference(ActivityType.CYCLING)

        assertTrue(walk.enabled)
        assertEquals(HydrationReminderMode.TIME, walk.mode)
        assertEquals(25, walk.timeIntervalMinutes)

        assertTrue(run.enabled)
        assertEquals(HydrationReminderMode.DISTANCE, run.mode)
        assertEquals(3.5, run.distanceIntervalKm, 0.001)

        assertFalse(cycle.enabled)
        assertEquals(HydrationReminderMode.BOTH, cycle.mode)

        // Custom validation bounds
        assertNull(HydrationIntervalPresets.validateTimeMinutes(0))
        assertNull(HydrationIntervalPresets.validateTimeMinutes(250))
        assertEquals(45, HydrationIntervalPresets.validateTimeMinutes(45))
        assertNull(HydrationIntervalPresets.validateDistanceKm(0.05))
        assertNull(HydrationIntervalPresets.validateDistanceKm(150.0))
        assertEquals(2.5, HydrationIntervalPresets.validateDistanceKm(2.5)!!, 0.001)
    }
}
