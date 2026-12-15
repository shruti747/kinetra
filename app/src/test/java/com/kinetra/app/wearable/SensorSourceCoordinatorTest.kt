package com.kinetra.app.wearable

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorSourceCoordinatorTest {

    @Test
    fun `watch first selection promotes to WATCH_PRIMARY only after fresh telemetry`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)

        val beforeSample = coordinator.getTelemetry(estimatedCalories = 40, nowMs = 1_000L)
        assertEquals(WatchSourceStatus.WATCH_CONNECTED, beforeSample.status)
        assertNull(beforeSample.heartRateBpm)
        assertEquals("Heart Rate Unavailable", beforeSample.heartRateSourceLabel)

        coordinator.onWatchHeartRateSample(bpm = 132, nowMs = 2_000L)
        val afterSample = coordinator.getTelemetry(estimatedCalories = 42, nowMs = 2_500L)
        assertEquals(WatchSourceStatus.WATCH_PRIMARY, afterSample.status)
        assertEquals(132, afterSample.heartRateBpm)
        assertEquals("Fastrack Smart", afterSample.heartRateSourceLabel)
        assertEquals("Fastrack Volt S1 – Connected", afterSample.bannerText)
    }

    @Test
    fun `watch disconnect clears heart rate and activates phone fallback`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)
        coordinator.onWatchHeartRateSample(128, 1_000L)

        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.DISCONNECTED, 5_000L)
        val telemetry = coordinator.getTelemetry(estimatedCalories = 50, nowMs = 5_500L)

        assertEquals(WatchSourceStatus.PHONE_FALLBACK, telemetry.status)
        assertNull(telemetry.heartRateBpm)
        assertEquals("Heart Rate Unavailable", telemetry.heartRateSourceLabel)
        assertEquals("Watch disconnected – Phone fallback active", telemetry.bannerText)
    }

    @Test
    fun `phone step sensor provides fallback steps when watch steps are absent`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)
        coordinator.setPhoneStepSensorAvailable(true)
        coordinator.onWatchHeartRateSample(120, 1_000L)
        coordinator.onPhoneStepSample(phoneSessionSteps = 245, nowMs = 2_000L)

        val telemetry = coordinator.getTelemetry(estimatedCalories = 30, nowMs = 2_500L)
        assertEquals(245, telemetry.steps)
        assertEquals("Phone Step Sensor", telemetry.stepsSourceLabel)
    }

    @Test
    fun `watch reconnect stays WATCH_CONNECTED until fresh valid measurement arrives`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)
        coordinator.onWatchHeartRateSample(118, 1_000L)
        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.RECONNECTING, 5_000L)

        val reconnecting = coordinator.getTelemetry(estimatedCalories = 20, nowMs = 5_200L)
        assertEquals(WatchSourceStatus.WATCH_RECONNECTING, reconnecting.status)
        assertNull(reconnecting.heartRateBpm)

        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.CONNECTED, 8_000L)
        val reconnectedNoData = coordinator.getTelemetry(estimatedCalories = 25, nowMs = 8_500L)
        assertEquals(WatchSourceStatus.WATCH_CONNECTED, reconnectedNoData.status)
        assertNull(reconnectedNoData.heartRateBpm)
    }

    @Test
    fun `revalidation of fresh watch data restores WATCH_PRIMARY and shows restored banner`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)
        coordinator.onWatchHeartRateSample(115, 1_000L)
        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.DISCONNECTED, 4_000L)
        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.CONNECTED, 7_000L)
        coordinator.onWatchHeartRateSample(126, 7_500L)

        val restored = coordinator.getTelemetry(estimatedCalories = 35, nowMs = 8_000L)
        assertEquals(WatchSourceStatus.WATCH_PRIMARY, restored.status)
        assertEquals(126, restored.heartRateBpm)
        assertEquals("Fastrack Smart reconnected – Watch measurements restored", restored.bannerText)
    }

    @Test
    fun `no duplicate steps across watch to phone and phone to watch transitions`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)

        // Watch sends initial baseline 1000, then +50 steps
        coordinator.onWatchStepSample(1000, 1_000L)
        coordinator.onWatchStepSample(1050, 2_000L)
        // Phone sensor also ticking in background should not double-count
        coordinator.onPhoneStepSample(80, 2_000L)
        assertEquals(50, coordinator.getTelemetry(0, 2_500L).steps)

        // Watch disconnects; phone resumes at 80 (baseline) then +15 -> 95
        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.DISCONNECTED, 3_000L)
        coordinator.onPhoneStepSample(80, 3_500L)
        coordinator.onPhoneStepSample(95, 4_500L)
        assertEquals(65, coordinator.getTelemetry(0, 4_600L).steps)

        // Watch reconnects at 1070 (fresh baseline) then +10 -> 1080
        coordinator.onWatchConnectionStateChanged("Fastrack Volt S1", WearableConnectionState.CONNECTED, 5_000L)
        coordinator.onWatchStepSample(1070, 5_200L)
        coordinator.onWatchStepSample(1080, 5_500L)
        assertEquals(75, coordinator.getTelemetry(0, 5_600L).steps)
    }

    @Test
    fun `stale heart rate expires to Heart Rate Unavailable`() {
        val coordinator = SensorSourceCoordinator(hrStaleTimeoutMs = 15_000L)
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)
        coordinator.onWatchHeartRateSample(140, 1_000L)

        assertTrue(coordinator.isWatchHeartRateFresh(10_000L))
        assertFalse(coordinator.isWatchHeartRateFresh(17_000L))

        val staleTelemetry = coordinator.getTelemetry(estimatedCalories = 60, nowMs = 17_000L)
        assertNull(staleTelemetry.heartRateBpm)
        assertEquals("Heart Rate Unavailable", staleTelemetry.heartRateSourceLabel)
        assertEquals(WatchSourceStatus.WATCH_CONNECTED, staleTelemetry.status)
    }

    @Test
    fun `gps and distance remain Phone GPS even when watch disconnects`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.DISCONNECTED)
        val telemetry = coordinator.getTelemetry(estimatedCalories = 100, nowMs = 10_000L)

        assertEquals("Phone GPS", telemetry.gpsSourceLabel)
        assertEquals("Phone GPS", telemetry.distanceSourceLabel)
    }

    @Test
    fun `calories use MET estimate unless fresh watch calories are provided`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)

        val estimated = coordinator.getTelemetry(estimatedCalories = 88, nowMs = 2_000L)
        assertEquals(88, estimated.calories)
        assertTrue(estimated.caloriesEstimated)
        assertEquals("Estimated (MET)", estimated.caloriesSourceLabel)

        coordinator.onWatchCaloriesSample(calories = 94, nowMs = 3_000L)
        val fromWatch = coordinator.getTelemetry(estimatedCalories = 88, nowMs = 3_500L)
        assertEquals(94, fromWatch.calories)
        assertFalse(fromWatch.caloriesEstimated)
        assertEquals("Fastrack Smart", fromWatch.caloriesSourceLabel)
    }

    @Test
    fun `invalid heart rate values are ignored`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset("Fastrack Volt S1", WearableConnectionState.CONNECTED)

        coordinator.onWatchHeartRateSample(bpm = 0, nowMs = 1_000L)
        coordinator.onWatchHeartRateSample(bpm = 290, nowMs = 2_000L)

        val telemetry = coordinator.getTelemetry(estimatedCalories = 10, nowMs = 2_500L)
        assertNull(telemetry.heartRateBpm)
        assertEquals(WatchSourceStatus.WATCH_CONNECTED, telemetry.status)
    }

    @Test
    fun `snapshot export and restore preserves step baseline without double counting`() {
        val coordinator = SensorSourceCoordinator()
        coordinator.reset(null, WearableConnectionState.DISCONNECTED)
        coordinator.onPhoneStepSample(120, 1_000L)
        val snapshot = coordinator.exportSnapshot()

        val restored = SensorSourceCoordinator()
        restored.restoreSnapshot(snapshot)
        restored.onPhoneStepSample(120, 2_000L)
        restored.onPhoneStepSample(135, 3_000L)

        assertEquals(135, restored.getTelemetry(0, 3_500L).steps)
    }
}
