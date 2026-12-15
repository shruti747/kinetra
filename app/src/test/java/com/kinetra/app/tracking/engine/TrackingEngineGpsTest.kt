package com.kinetra.app.tracking.engine

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsConnectionStatus
import com.kinetra.app.tracking.model.GpsPoint
import org.junit.Assert.*
import org.junit.Test

class TrackingEngineGpsTest {

    @Test
    fun `resolveGpsConnectionStatus returns distinct honest states`() {
        assertEquals(
            GpsConnectionStatus.PERMISSION_REQUIRED,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = false,
                isLocationEnabled = true,
                accuracyMeters = 8f,
                lastFixAgeMs = 500L,
                searchingElapsedMs = 1000L
            )
        )
        assertEquals(
            GpsConnectionStatus.LOCATION_DISABLED,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = true,
                isLocationEnabled = false,
                accuracyMeters = 8f,
                lastFixAgeMs = 500L,
                searchingElapsedMs = 1000L
            )
        )
        assertEquals(
            GpsConnectionStatus.SEARCHING,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = true,
                isLocationEnabled = true,
                accuracyMeters = null,
                lastFixAgeMs = Long.MAX_VALUE,
                searchingElapsedMs = 3000L
            )
        )
        assertEquals(
            GpsConnectionStatus.UNAVAILABLE,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = true,
                isLocationEnabled = true,
                accuracyMeters = null,
                lastFixAgeMs = Long.MAX_VALUE,
                searchingElapsedMs = TrackingEngine.SEARCHING_DIAGNOSTIC_TIMEOUT_MS
            )
        )
        assertEquals(
            GpsConnectionStatus.WEAK,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = true,
                isLocationEnabled = true,
                accuracyMeters = 35f,
                lastFixAgeMs = 1000L,
                searchingElapsedMs = 5000L
            )
        )
        assertEquals(
            GpsConnectionStatus.CONNECTED,
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = true,
                isLocationEnabled = true,
                accuracyMeters = 10f,
                lastFixAgeMs = 1000L,
                searchingElapsedMs = 5000L
            )
        )
    }

    @Test
    fun `initial fix up to 45m is accepted and legitimate walking movement updates distance`() {
        val p1 = GpsPoint(latitude = 13.08270, longitude = 80.27070, timestamp = 1_000_000L, accuracyMeters = 42f)
        assertTrue(
            TrackingEngine.isValidGpsUpdate(
                lastPoint = null,
                newPoint = p1,
                accuracyMeters = 42f,
                activityType = ActivityType.WALKING
            )
        )

        // ~15m north over 10 seconds (~1.5 m/s walking pace)
        val p2 = GpsPoint(latitude = 13.082835, longitude = 80.27070, timestamp = 1_010_000L, accuracyMeters = 12f, speedMps = 1.5f)
        assertTrue(
            TrackingEngine.isValidGpsUpdate(
                lastPoint = p1,
                newPoint = p2,
                accuracyMeters = 12f,
                activityType = ActivityType.WALKING
            )
        )
        val dist = TrackingEngine.haversineDistanceMeters(p1, p2)
        assertTrue(dist in 10.0..20.0)
        assertFalse(TrackingEngine.isStationaryDrift(dist, p2.speedMps, p2.accuracyMeters))
    }

    @Test
    fun `stationary drift and impossible speed jumps remain rejected`() {
        assertTrue(TrackingEngine.isStationaryDrift(segmentMeters = 2.0, speedMps = 0.1f, accuracyMeters = 18f))

        val p1 = GpsPoint(latitude = 13.08270, longitude = 80.27070, timestamp = 1_000_000L, accuracyMeters = 10f)
        // ~1.1 km in 2 seconds -> impossible walking speed
        val teleport = GpsPoint(latitude = 13.09270, longitude = 80.27070, timestamp = 1_002_000L, accuracyMeters = 10f)
        assertFalse(
            TrackingEngine.isValidGpsUpdate(
                lastPoint = p1,
                newPoint = teleport,
                accuracyMeters = 10f,
                activityType = ActivityType.WALKING
            )
        )
    }
}
