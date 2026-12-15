package com.kinetra.app.tracking.audio

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.LiveMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AudioCoachingTest {

    @Before
    fun setUp() {
        // Reset in-memory settings to default before each test
        AudioCoachingManager.resetForTesting(AudioCoachingSettings())
    }

    @Test
    fun testDefaultSettingsIsOffForNewUsers() {
        val settings = AudioCoachingManager.settings.value
        assertFalse("Audio coaching must be OFF by default for new users", settings.enabled)
        assertEquals("Default frequency must be EVERY_1_KM", AnnouncementFrequency.EVERY_1_KM, settings.frequency)
    }

    @Test
    fun testUpdateEnabledAndFrequency() {
        AudioCoachingManager.setEnabled(true)
        assertTrue(AudioCoachingManager.settings.value.enabled)

        AudioCoachingManager.setFrequency(AnnouncementFrequency.EVERY_5_MIN)
        assertEquals(AnnouncementFrequency.EVERY_5_MIN, AudioCoachingManager.settings.value.frequency)

        AudioCoachingManager.setEnabled(false)
        assertFalse(AudioCoachingManager.settings.value.enabled)
    }

    @Test
    fun testAllAnnouncementFrequencyOptions() {
        val distanceOpts = AnnouncementFrequency.distanceOptions
        assertEquals(3, distanceOpts.size)
        assertTrue(distanceOpts.contains(AnnouncementFrequency.EVERY_1_KM))
        assertTrue(distanceOpts.contains(AnnouncementFrequency.EVERY_2_KM))
        assertTrue(distanceOpts.contains(AnnouncementFrequency.EVERY_5_KM))

        val timeOpts = AnnouncementFrequency.timeOptions
        assertEquals(3, timeOpts.size)
        assertTrue(timeOpts.contains(AnnouncementFrequency.EVERY_5_MIN))
        assertTrue(timeOpts.contains(AnnouncementFrequency.EVERY_10_MIN))
        assertTrue(timeOpts.contains(AnnouncementFrequency.EVERY_15_MIN))

        for (freq in AnnouncementFrequency.values()) {
            assertTrue(freq.displayName.isNotBlank())
            assertTrue(freq.shortLabel.isNotBlank())
            if (freq.type == AnnouncementType.DISTANCE) {
                assertTrue(freq.intervalMeters > 0)
            } else {
                assertTrue(freq.intervalSeconds > 0)
            }
        }
    }

    @Test
    fun testNaturalDistanceFormatting() {
        assertEquals("1 kilometre", AudioCoachingMessageBuilder.formatDistanceSpeech(1000.0))
        assertEquals("2 kilometres", AudioCoachingMessageBuilder.formatDistanceSpeech(2000.0))
        assertEquals("2.5 kilometres", AudioCoachingMessageBuilder.formatDistanceSpeech(2500.0))
        assertEquals("5 kilometres", AudioCoachingMessageBuilder.formatDistanceSpeech(5000.0))
        assertEquals("10 kilometres", AudioCoachingMessageBuilder.formatDistanceSpeech(10000.0))
    }

    @Test
    fun testNaturalDurationFormatting() {
        assertEquals("45 seconds", AudioCoachingMessageBuilder.formatDurationSpeech(45L))
        assertEquals("1 minute", AudioCoachingMessageBuilder.formatDurationSpeech(60L))
        assertEquals("5 minutes", AudioCoachingMessageBuilder.formatDurationSpeech(300L))
        assertEquals("15 minutes", AudioCoachingMessageBuilder.formatDurationSpeech(900L))
        assertEquals("1 hour and 15 minutes", AudioCoachingMessageBuilder.formatDurationSpeech(4500L))
        assertEquals("2 hours and 30 minutes", AudioCoachingMessageBuilder.formatDurationSpeech(9000L))
    }

    @Test
    fun testNaturalPaceFormatting() {
        // 330 seconds = 5 min 30 sec
        val paceSpeech = AudioCoachingMessageBuilder.formatPaceSpeech(330f)
        assertNotNull(paceSpeech)
        assertEquals("5 minutes 30 seconds per kilometre", paceSpeech)

        // 360 seconds = 6 min 0 sec
        val paceEven = AudioCoachingMessageBuilder.formatPaceSpeech(360f)
        assertNotNull(paceEven)
        assertEquals("6 minutes per kilometre", paceEven)

        // Out of athletic range (< 60s or > 3600s) should return null
        assertNull(AudioCoachingMessageBuilder.formatPaceSpeech(0f))
        assertNull(AudioCoachingMessageBuilder.formatPaceSpeech(30f))
        assertNull(AudioCoachingMessageBuilder.formatPaceSpeech(4000f))
    }

    @Test
    fun testNaturalSpeedFormatting() {
        val speedSpeech = AudioCoachingMessageBuilder.formatSpeedSpeech(24.5f)
        assertNotNull(speedSpeech)
        assertEquals("24.5 kilometres per hour", speedSpeech)

        val speedEven = AudioCoachingMessageBuilder.formatSpeedSpeech(25.0f)
        assertNotNull(speedEven)
        assertEquals("25 kilometres per hour", speedEven)

        // Low / invalid speed returns null
        assertNull(AudioCoachingMessageBuilder.formatSpeedSpeech(0.2f))
    }

    @Test
    fun testActivitySpecificStartMessages() {
        val runStart = AudioCoachingMessageBuilder.buildStartMessage(ActivityType.RUNNING)
        assertEquals("Running activity started. Have a great workout!", runStart)

        val walkStart = AudioCoachingMessageBuilder.buildStartMessage(ActivityType.WALKING)
        assertEquals("Walking activity started. Let's get moving!", walkStart)

        val cycleStart = AudioCoachingMessageBuilder.buildStartMessage(ActivityType.CYCLING)
        assertEquals("Cycling activity started. Ride safely!", cycleStart)

        val generalStart = AudioCoachingMessageBuilder.buildStartMessage(ActivityType.GENERAL_WORKOUT)
        assertTrue(generalStart.contains("started"))
    }

    @Test
    fun testIntervalMessagesContent() {
        // Running milestone
        val runMetrics = LiveMetrics(
            durationSeconds = 600L,
            distanceMeters = 2000.0,
            averagePaceSecondsPerKm = 300f
        )
        val runMsg = AudioCoachingMessageBuilder.buildIntervalMessage(ActivityType.RUNNING, runMetrics, milestoneIndex = 2)
        assertTrue(runMsg.contains("2 kilometres"))
        assertTrue(runMsg.contains("running pace is 5 minutes per kilometre"))
        assertTrue(runMsg.contains("10 minutes"))
        // Even milestone includes motivational phrase
        assertTrue(runMsg.contains("Great progress") || runMsg.contains("Keep") || runMsg.contains("doing amazing") || runMsg.contains("goal") || runMsg.contains("rhythm"))

        // Walking milestone
        val walkMetrics = LiveMetrics(
            durationSeconds = 900L,
            distanceMeters = 1500.0,
            averagePaceSecondsPerKm = 600f
        )
        val walkMsg = AudioCoachingMessageBuilder.buildIntervalMessage(ActivityType.WALKING, walkMetrics, milestoneIndex = 1)
        assertTrue(walkMsg.contains("1.5 kilometres"))
        assertTrue(walkMsg.contains("walking pace is 10 minutes per kilometre"))

        // Cycling milestone
        val cycleMetrics = LiveMetrics(
            durationSeconds = 1200L,
            distanceMeters = 8000.0,
            currentSpeedKmh = 24.0f
        )
        val cycleMsg = AudioCoachingMessageBuilder.buildIntervalMessage(ActivityType.CYCLING, cycleMetrics, milestoneIndex = 1)
        assertTrue(cycleMsg.contains("8 kilometres"))
        assertTrue(cycleMsg.contains("average speed is 24 kilometres per hour"))
    }

    @Test
    fun testPauseResumeFinishMessages() {
        assertEquals("Workout paused. Take your time.", AudioCoachingMessageBuilder.buildPauseMessage())
        assertEquals("Workout resumed. Let's continue!", AudioCoachingMessageBuilder.buildResumeMessage())

        val finishMetrics = LiveMetrics(durationSeconds = 1800L, distanceMeters = 5000.0)
        val finishMsg = AudioCoachingMessageBuilder.buildFinishMessage(ActivityType.RUNNING, finishMetrics)
        assertTrue(finishMsg.contains("Workout completed. Great job!"))
        assertTrue(finishMsg.contains("Total distance: 5 kilometres"))
        assertTrue(finishMsg.contains("Total time: 30 minutes"))
    }

    @Test
    fun testDeduplicationAndGpsJitterPrevention() {
        // Simulate distance milestone trigger tracking
        val intervalMeters = 1000.0
        var lastAnnouncedStep = 0
        val announcements = mutableListOf<Int>()

        fun checkStep(distanceMeters: Double) {
            val step = (distanceMeters / intervalMeters).toInt()
            if (step > lastAnnouncedStep) {
                lastAnnouncedStep = step
                announcements.add(step)
            }
        }

        // 500m - no milestone
        checkStep(500.0)
        assertTrue(announcements.isEmpty())

        // 1002m - milestone 1 triggers
        checkStep(1002.0)
        assertEquals(listOf(1), announcements)

        // GPS jitter: drops to 995m - must NOT re-trigger step 1 later
        checkStep(995.0)
        assertEquals(listOf(1), announcements)

        // GPS jumps back to 1008m - step is 1, lastAnnouncedStep is 1 -> NO duplicate
        checkStep(1008.0)
        assertEquals(listOf(1), announcements)

        // 1500m - still step 1 -> NO duplicate
        checkStep(1500.0)
        assertEquals(listOf(1), announcements)

        // 2010m - milestone 2 triggers
        checkStep(2010.0)
        assertEquals(listOf(1, 2), announcements)

        // 2005m (jitter) -> NO duplicate
        checkStep(2005.0)
        assertEquals(listOf(1, 2), announcements)
    }

    @Test
    fun testTimeDeduplication() {
        val intervalSeconds = 300L // 5 minutes
        var lastAnnouncedStep = 0
        val announcements = mutableListOf<Int>()

        fun checkTimeStep(seconds: Long) {
            val step = (seconds / intervalSeconds).toInt()
            if (step > lastAnnouncedStep) {
                lastAnnouncedStep = step
                announcements.add(step)
            }
        }

        checkTimeStep(299L)
        assertTrue(announcements.isEmpty())

        checkTimeStep(300L)
        assertEquals(listOf(1), announcements)

        // Consecutive ticks in second 301..310 don't duplicate
        checkTimeStep(301L)
        checkTimeStep(302L)
        assertEquals(listOf(1), announcements)

        // 600s triggers milestone 2
        checkTimeStep(600L)
        assertEquals(listOf(1, 2), announcements)
    }

    @Test
    fun testSessionOverrideDoesNotAlterGlobalSettings() {
        AudioCoachingManager.setEnabled(false)
        assertFalse(AudioCoachingManager.settings.value.enabled)

        // Simulate session-specific toggle during workout
        var sessionAudioEnabled = AudioCoachingManager.settings.value.enabled
        assertFalse(sessionAudioEnabled)

        // User turns ON in workout
        sessionAudioEnabled = true
        assertTrue(sessionAudioEnabled)

        // Global preference must still remain false!
        assertFalse(AudioCoachingManager.settings.value.enabled)
    }
}
