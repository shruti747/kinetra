package com.kinetra.app.tracking

import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsAccuracyLevel
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.LiveMetrics
import com.kinetra.app.tracking.route.PlannedRoute
import com.kinetra.app.tracking.route.RouteProgressCalculator
import org.junit.Assert.*
import org.junit.Test

class PhoneTrackingAndRouteTest {

    @Test
    fun gpsValidation_rejectsInaccurateDuplicateAndTeleportPoints() {
        val baseTime = 1_700_000_000_000L
        val p1 = GpsPoint(latitude = 51.5000, longitude = -0.1000, timestamp = baseTime)

        // Poor accuracy (>40m) rejected
        val poorFix = GpsPoint(latitude = 51.5001, longitude = -0.1000, timestamp = baseTime + 2000)
        assertFalse(TrackingEngine.isValidGpsUpdate(p1, poorFix, accuracyMeters = 55f))

        // Duplicate / older timestamp rejected
        val dupFix = GpsPoint(latitude = 51.5001, longitude = -0.1000, timestamp = baseTime)
        assertFalse(TrackingEngine.isValidGpsUpdate(p1, dupFix, accuracyMeters = 8f))

        // Impossible teleport spike (>42 m/s) rejected (~11 km in 2s)
        val teleportFix = GpsPoint(latitude = 51.6000, longitude = -0.1000, timestamp = baseTime + 2000)
        assertFalse(TrackingEngine.isValidGpsUpdate(p1, teleportFix, accuracyMeters = 10f))

        // Valid realistic running step (~12 meters in 3s = 4 m/s) accepted
        val validFix = GpsPoint(latitude = 51.50011, longitude = -0.1000, timestamp = baseTime + 3000)
        assertTrue(TrackingEngine.isValidGpsUpdate(p1, validFix, accuracyMeters = 8f))
    }

    @Test
    fun gpsAccuracyClassification_honestSignalFeedback() {
        assertEquals(GpsAccuracyLevel.GOOD, TrackingEngine.classifyGpsAccuracy(6f, true, 1000L))
        assertEquals(GpsAccuracyLevel.MODERATE, TrackingEngine.classifyGpsAccuracy(18f, true, 1000L))
        assertEquals(GpsAccuracyLevel.POOR, TrackingEngine.classifyGpsAccuracy(35f, true, 1000L))

        // Signal lost (>15s stale) or GPS disabled -> UNAVAILABLE
        assertEquals(GpsAccuracyLevel.UNAVAILABLE, TrackingEngine.classifyGpsAccuracy(8f, true, 20_000L))
        assertEquals(GpsAccuracyLevel.UNAVAILABLE, TrackingEngine.classifyGpsAccuracy(8f, false, 1000L))
        assertEquals(GpsAccuracyLevel.UNAVAILABLE, TrackingEngine.classifyGpsAccuracy(null, true, 1000L))
    }

    @Test
    fun elevationCalculation_filtersNoiseAndPoorAccuracy() {
        assertEquals(0.0, TrackingEngine.calculatePositiveElevationDelta(10.0, 10.8, true, 8f), 0.001)
        assertEquals(0.0, TrackingEngine.calculatePositiveElevationDelta(10.0, 20.0, true, 30f), 0.001)
        assertEquals(0.0, TrackingEngine.calculatePositiveElevationDelta(10.0, 20.0, false, 8f), 0.001)
        assertEquals(5.0, TrackingEngine.calculatePositiveElevationDelta(10.0, 15.0, true, 10f), 0.001)
    }

    @Test
    fun liveMetrics_neverFabricatesUnavailableFields() {
        val empty = LiveMetrics()
        assertNull(empty.heartRate)
        assertNull(empty.steps)
        assertNull(empty.elevationGainMeters)
        assertEquals("--", empty.formattedSpeed)
        assertEquals("-- km/h", empty.formattedAverageSpeed)
        assertEquals("--", empty.formattedElevation)
        assertEquals("--'--\"", empty.formattedPace)
        assertEquals("--", empty.formattedGpsAccuracy)
    }

    @Test
    fun activityType_outdoorGpsAndNonGpsDistinction() {
        assertTrue(ActivityType.RUNNING.usesPhoneGps)
        assertTrue(ActivityType.WALKING.usesPhoneGps)
        assertTrue(ActivityType.CYCLING.usesPhoneGps)
        assertFalse(ActivityType.INDOOR_WORKOUT.usesPhoneGps)
        assertFalse(ActivityType.SWIMMING.usesPhoneGps)
    }

    @Test
    fun routePlanner_calculatesLoopDistanceAndFollowingProgress() {
        val waypoints = RouteProgressCalculator.buildLoopWaypoints(51.5000, -0.1000, 4000.0)
        val totalDist = RouteProgressCalculator.calculatePathLengthMeters(waypoints)
        assertEquals(4000.0, totalDist, 120.0)

        val route = PlannedRoute(
            id = "test_loop",
            name = "Test 4K Loop",
            activityType = ActivityType.RUNNING,
            waypoints = waypoints,
            totalDistanceMeters = totalDist
        )

        // When GPS fix is unavailable -> never fabricate remaining distance
        val noFix = RouteProgressCalculator.evaluateRouteProgress(null, route)
        assertFalse(noFix.hasReliableFix)
        assertNull(noFix.remainingRouteMeters)

        // At midpoint waypoint index 2 (~halfway = 2000m done, ~2000m remaining)
        val atMidpoint = RouteProgressCalculator.evaluateRouteProgress(waypoints[2], route)
        assertTrue(atMidpoint.hasReliableFix)
        assertFalse(atMidpoint.isOffRoute)
        assertNotNull(atMidpoint.remainingRouteMeters)
        assertEquals(2000.0, atMidpoint.remainingRouteMeters!!, 150.0)

        // Far away (>85m) -> flagged Off Route without stopping GPS tracking
        val farPoint = GpsPoint(waypoints[0].latitude + 0.01, waypoints[0].longitude)
        val offRoute = RouteProgressCalculator.evaluateRouteProgress(farPoint, route)
        assertTrue(offRoute.isOffRoute)
    }

    @Test
    fun activitySpecificGpsSpeedAndStationaryDriftFiltersRejectSpikes() {
        val p1 = GpsPoint(51.5000, -0.1000, timestamp = 1_000_000L, accuracyMeters = 8f, speedMps = 1.4f)
        // 100m jump in 2s = 50 m/s -> rejected for WALKING (max 6.5 m/s)
        val spike = GpsPoint(51.5009, -0.1000, timestamp = 1_002_000L, accuracyMeters = 8f, speedMps = 50f)
        assertFalse(
            TrackingEngine.isValidGpsUpdate(
                lastPoint = p1,
                newPoint = spike,
                accuracyMeters = 8f,
                activityType = ActivityType.WALKING
            )
        )
        // Stationary drift: 2.0m segment with 0.1 m/s speed and 18m coarse accuracy -> rejected
        assertTrue(TrackingEngine.isStationaryDrift(segmentMeters = 2.0, speedMps = 0.1f, accuracyMeters = 18f))
        assertFalse(TrackingEngine.isStationaryDrift(segmentMeters = 4.5, speedMps = 1.3f, accuracyMeters = 8f))
    }
}
