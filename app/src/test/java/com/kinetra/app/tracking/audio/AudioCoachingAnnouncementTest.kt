package com.kinetra.app.tracking.audio

import com.kinetra.app.tracking.model.ActivityType
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AudioCoachingAnnouncementTest {

    @Before
    fun setUp() {
        AudioCoachingManager.resetForTesting()
    }

    @Test
    fun `start messages match exact required announcements per sport`() {
        assertEquals(
            "Walking activity started. Let's get moving!",
            AudioCoachingMessageBuilder.buildStartMessage(ActivityType.WALKING)
        )
        assertEquals(
            "Running activity started. Have a great workout!",
            AudioCoachingMessageBuilder.buildStartMessage(ActivityType.RUNNING)
        )
        assertEquals(
            "Cycling activity started. Ride safely!",
            AudioCoachingMessageBuilder.buildStartMessage(ActivityType.CYCLING)
        )
    }

    @Test
    fun `pause and resume messages match exact required announcements`() {
        assertEquals("Workout paused. Take your time.", AudioCoachingMessageBuilder.buildPauseMessage())
        assertEquals("Workout resumed. Let's continue!", AudioCoachingMessageBuilder.buildResumeMessage())
    }

    @Test
    fun `AudioCoachingManager respects enabled toggle`() {
        assertFalse(AudioCoachingManager.settings.value.enabled)
        AudioCoachingManager.setEnabled(true)
        assertTrue(AudioCoachingManager.settings.value.enabled)
        AudioCoachingManager.setEnabled(false)
        assertFalse(AudioCoachingManager.settings.value.enabled)
    }
}
