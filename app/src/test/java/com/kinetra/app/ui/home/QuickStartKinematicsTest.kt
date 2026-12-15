package com.kinetra.app.ui.home

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI

class QuickStartKinematicsTest {

    @Test
    fun `cycle durations are faster for running than cycling and walking`() {
        assertTrue(QuickStartKinematics.RUN_CYCLE_MS in 450..650)
        assertTrue(QuickStartKinematics.CYCLE_PEDAL_MS in 700..900)
        assertTrue(QuickStartKinematics.WALK_CYCLE_MS in 900..1100)
        assertTrue(QuickStartKinematics.RUN_CYCLE_MS < QuickStartKinematics.CYCLE_PEDAL_MS)
        assertTrue(QuickStartKinematics.CYCLE_PEDAL_MS < QuickStartKinematics.WALK_CYCLE_MS)
    }

    @Test
    fun `walk and run poses loop seamlessly between phase 0 and phase 1`() {
        val w0 = QuickStartKinematics.walkPose(0f)
        val w1 = QuickStartKinematics.walkPose(1f)
        assertEquals(w0.leftHipAngleRad, w1.leftHipAngleRad, 1e-4f)
        assertEquals(w0.bounceYFraction, w1.bounceYFraction, 1e-4f)

        val r0 = QuickStartKinematics.runPose(0f)
        val r1 = QuickStartKinematics.runPose(1f)
        assertEquals(r0.leftHipAngleRad, r1.leftHipAngleRad, 1e-4f)
        assertEquals(r0.bounceYFraction, r1.bounceYFraction, 1e-4f)

        // Running leans further forward than walking
        assertTrue(r0.torsoLeanRad > w0.torsoLeanRad)
    }

    @Test
    fun `arms swing opposite to legs during walk and run`() {
        val w = QuickStartKinematics.walkPose(0.25f)
        assertTrue(w.leftHipAngleRad > 0f)
        assertTrue(w.leftShoulderAngleRad < 0f)
        assertTrue(w.rightHipAngleRad < 0f)
        assertTrue(w.rightShoulderAngleRad > 0f)
    }

    @Test
    fun `cycling pedal rotates 360 degrees and knee IK stays finite`() {
        val hip = QuickStartKinematics.Joint2D(18f, 22f)
        val p0 = QuickStartKinematics.pedalPoint(22f, 34f, 5f, 0f)
        val pHalf = QuickStartKinematics.pedalPoint(22f, 34f, 5f, PI.toFloat())
        assertEquals(27f, p0.x, 1e-3f)
        assertEquals(17f, pHalf.x, 1e-3f)

        val knee = QuickStartKinematics.solveKneeJoint(hip, p0, thighLen = 10f, shinLen = 10f)
        assertFalse(knee.x.isNaN())
        assertFalse(knee.y.isNaN())
    }
}

