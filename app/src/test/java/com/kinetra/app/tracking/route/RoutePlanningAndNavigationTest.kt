package com.kinetra.app.tracking.route

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.WorkoutSession
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePlanningAndNavigationTest {

    @Test
    fun sportProfileMapsActivityTypesToHonestOrsProfiles() {
        val run = RouteSportProfile.fromActivityType(ActivityType.RUNNING)
        val walk = RouteSportProfile.fromActivityType(ActivityType.WALKING)
        val cycle = RouteSportProfile.fromActivityType(ActivityType.CYCLING)

        assertEquals("foot-walking", run.orsProfile)
        assertEquals("foot-walking", walk.orsProfile)
        assertEquals("cycling-regular", cycle.orsProfile)
        assertTrue(run.routingDisclaimer.contains("foot-walking"))
        assertTrue(cycle.routingDisclaimer.contains("cycling-regular"))
    }

    @Test
    fun parseOrsGeoJsonExtractsCoordinatesStepsElevationAndAlternatives() {
        val sampleGeoJson = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": {
                    "summary": { "distance": 2450.5, "duration": 980.0 },
                    "ascent": 42.3,
                    "descent": 38.1,
                    "segments": [
                      {
                        "steps": [
                          {
                            "distance": 450.0,
                            "duration": 180.0,
                            "type": 11,
                            "instruction": "Head north on Park Ave",
                            "name": "Park Ave",
                            "way_points": [0, 1]
                          },
                          {
                            "distance": 2000.5,
                            "duration": 800.0,
                            "type": 0,
                            "instruction": "Turn left onto River Path",
                            "name": "River Path",
                            "way_points": [1, 2]
                          }
                        ]
                      }
                    ]
                  },
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [-0.0390, 51.5366, 12.0],
                      [-0.0390, 51.5400, 28.0],
                      [-0.0420, 51.5400, 19.0]
                    ]
                  }
                },
                {
                  "type": "Feature",
                  "properties": {
                    "summary": { "distance": 2610.0, "duration": 1040.0 },
                    "segments": []
                  },
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [
                      [-0.0390, 51.5366],
                      [-0.0420, 51.5400]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val start = RouteWaypoint("Victoria Park", 51.5366, -0.0390)
        val end = RouteWaypoint("Canal Gate", 51.5400, -0.0420)

        val routes = RouteGeometryParser.parseOrsGeoJsonCollection(
            geoJson = sampleGeoJson,
            activityType = ActivityType.RUNNING,
            startPoint = start,
            destinationPoint = end,
            isCircular = false
        )

        assertEquals(2, routes.size)
        val primary = routes[0]
        assertEquals("Recommended Route", primary.optionLabel)
        assertEquals(3, primary.waypoints.size)
        assertEquals(51.5366, primary.waypoints[0].latitude, 0.0001)
        assertEquals(12.0, primary.waypoints[0].altitude, 0.01)
        assertTrue(primary.waypoints[0].hasAltitude)
        assertEquals(2450.5, primary.totalDistanceMeters, 0.1)
        assertEquals(980L, primary.estimatedDurationSeconds)
        assertEquals(42.3, primary.elevationGainMeters ?: 0.0, 0.1)
        assertEquals(38.1, primary.elevationLossMeters ?: 0.0, 0.1)
        assertEquals(2, primary.instructions.size)
        assertEquals("Head north on Park Ave", primary.instructions[0].instruction)

        val alt = routes[1]
        assertEquals("Alternative Route 1", alt.optionLabel)
        assertFalse(alt.waypoints[0].hasAltitude)
    }

    @Test
    fun geoJsonLineAndMarkerBuildersProduceValidFeatureCollections() {
        val pts = listOf(
            GpsPoint(51.5366, -0.0390),
            GpsPoint(51.5400, -0.0420)
        )
        val lineJson = JSONObject(RouteGeometryParser.toGeoJsonLineFeatureCollection(pts))
        assertEquals("FeatureCollection", lineJson.getString("type"))
        val lineFeatures = lineJson.getJSONArray("features")
        assertEquals(1, lineFeatures.length())
        assertEquals(
            "LineString",
            lineFeatures.getJSONObject(0).getJSONObject("geometry").getString("type")
        )

        val markerJson = JSONObject(
            RouteGeometryParser.toMarkerFeatureCollection(
                listOf("start" to pts.first(), "end" to pts.last())
            )
        )
        val markerFeatures = markerJson.getJSONArray("features")
        assertEquals(2, markerFeatures.length())
        assertEquals(
            "start",
            markerFeatures.getJSONObject(0).getJSONObject("properties").getString("kind")
        )
        assertEquals(
            "end",
            markerFeatures.getJSONObject(1).getJSONObject("properties").getString("kind")
        )
    }

    @Test
    fun elevationExtractorRequiresGenuineAltitudeMetadata() {
        val flatPoints = listOf(
            GpsPoint(51.5366, -0.0390, altitude = 0.0, hasAltitude = false),
            GpsPoint(51.5400, -0.0420, altitude = 0.0, hasAltitude = false)
        )
        assertTrue(RouteGeometryParser.extractElevationSamples(flatPoints).isEmpty())

        val points3d = listOf(
            GpsPoint(51.5366, -0.0390, altitude = 15.0, hasAltitude = true),
            GpsPoint(51.5380, -0.0405, altitude = 24.0, hasAltitude = true),
            GpsPoint(51.5400, -0.0420, altitude = 31.0, hasAltitude = true)
        )
        val samples = RouteGeometryParser.extractElevationSamples(points3d)
        assertEquals(3, samples.size)
        assertEquals(15f, samples.first().elevationMeters, 0.01f)
        assertEquals(31f, samples.last().elevationMeters, 0.01f)
    }

    @Test
    fun offRouteDebounceRequiresConsecutiveFixesAndRespectsCooldown() {
        val route = PlannedRoute(
            id = "rt_test",
            name = "Park Straight",
            activityType = ActivityType.RUNNING,
            waypoints = listOf(
                GpsPoint(51.5000, -0.1000),
                GpsPoint(51.5050, -0.1000)
            ),
            totalDistanceMeters = 556.0
        )
        val tracker = RouteNavigationTracker()
        val farOffPoint = GpsPoint(51.5020, -0.0950) // ~350m east

        // Fix 1 & 2 should not confirm off-route yet
        val tick1 = tracker.evaluateFix(farOffPoint, 10f, route, nowMillis = 100_000L)
        val tick2 = tracker.evaluateFix(farOffPoint, 10f, route, nowMillis = 105_000L)
        assertFalse(tick1.progress.isOffRoute)
        assertFalse(tick2.progress.isOffRoute)
        assertNull(tick1.spokenCue)

        // Fix 3 confirms off-route and fires spoken cue
        val tick3 = tracker.evaluateFix(farOffPoint, 10f, route, nowMillis = 110_000L)
        assertTrue(tick3.progress.isOffRoute)
        assertTrue(tick3.shouldShowOffRouteBanner)
        assertNotNull(tick3.spokenCue)

        // Fix 4 within cooldown does not repeat voice alert
        val tick4 = tracker.evaluateFix(farOffPoint, 10f, route, nowMillis = 120_000L)
        assertTrue(tick4.progress.isOffRoute)
        assertNull(tick4.spokenCue)

        // Fix 5 back on route clears consecutive off-route state
        val onRoutePoint = GpsPoint(51.5025, -0.1000)
        val tick5 = tracker.evaluateFix(onRoutePoint, 10f, route, nowMillis = 125_000L)
        assertFalse(tick5.progress.isOffRoute)
    }

    @Test
    fun turnByTurnTrackerAnnouncesApproachOnceAndAdvancesOnArrival() {
        val turnPoint = GpsPoint(51.5010, -0.1000)
        val destPoint = GpsPoint(51.5050, -0.1000)
        val route = PlannedRoute(
            id = "rt_turns",
            name = "Turn Route",
            activityType = ActivityType.WALKING,
            waypoints = listOf(GpsPoint(51.5000, -0.1000), turnPoint, destPoint),
            totalDistanceMeters = 556.0,
            instructions = listOf(
                RouteInstruction(
                    instruction = "Turn right onto Canal Walk",
                    waypointIndex = 1,
                    latitude = turnPoint.latitude,
                    longitude = turnPoint.longitude
                ),
                RouteInstruction(
                    instruction = "Arrive at destination",
                    waypointIndex = 2,
                    latitude = destPoint.latitude,
                    longitude = destPoint.longitude
                )
            )
        )
        val tracker = RouteNavigationTracker()

        // ~55m south of turnPoint -> triggers approach cue once
        val approaching55m = GpsPoint(51.5005, -0.1000)
        val t1 = tracker.evaluateFix(approaching55m, 8f, route, nowMillis = 10_000L)
        assertNotNull(t1.spokenCue)
        assertTrue(t1.spokenCue!!.contains("turn right onto Canal Walk", ignoreCase = true))

        // ~44m south -> still approaching same step, must NOT duplicate voice cue
        val approaching44m = GpsPoint(51.5006, -0.1000)
        val t2 = tracker.evaluateFix(approaching44m, 8f, route, nowMillis = 12_000L)
        assertNull(t2.spokenCue)

        // ~11m south -> within arrival radius (<= 25m), fires arrival cue & advances index to destination
        val arriving = GpsPoint(51.5009, -0.1000)
        val t3 = tracker.evaluateFix(arriving, 8f, route, nowMillis = 15_000L)
        assertEquals("Turn right onto Canal Walk", t3.spokenCue)
        assertEquals(1, t3.progress.currentInstructionIndex)
        assertEquals("Arrive at destination", t3.progress.nextInstructionText)
    }

    @Test
    fun durationEstimateUsesPersonalHistoryWhenAvailableAndFallsBackHonestly() {
        val route = PlannedRoute(
            id = "rt_5k",
            name = "5K Park",
            activityType = ActivityType.RUNNING,
            waypoints = listOf(GpsPoint(51.5, -0.1), GpsPoint(51.545, -0.1)),
            totalDistanceMeters = 5000.0,
            estimatedDurationSeconds = 1800L
        )

        // Manual workouts or insufficient history -> general fallback
        val manualOnly = listOf(
            WorkoutSession("1", ActivityType.RUNNING, 0L, 1L, 1500L, 5000.0, 12f, "5'00\"", 300, sourceType = "manual"),
            WorkoutSession("2", ActivityType.RUNNING, 0L, 1L, 1500L, 5000.0, 12f, "5'00\"", 300, sourceType = "manual")
        )
        val fallback = RouteRepository.estimateDurationForUser(route, manualOnly)
        assertFalse(fallback.isPersonalized)
        assertEquals(1800L, fallback.durationSeconds)
        assertTrue(fallback.basisLabel.contains("General"))

        // >= 2 real GPS workouts at 5:00/km (5000m in 1500s) -> 5K route predicted at 1500s
        val gpsWorkouts = listOf(
            WorkoutSession("3", ActivityType.RUNNING, 0L, 1L, 1500L, 5000.0, 12f, "5'00\"", 300, sourceType = "gps_estimate"),
            WorkoutSession("4", ActivityType.RUNNING, 0L, 1L, 1500L, 5000.0, 12f, "5'00\"", 300, sourceType = "gps_estimate")
        )
        val personalized = RouteRepository.estimateDurationForUser(route, gpsWorkouts)
        assertTrue(personalized.isPersonalized)
        assertEquals(1500L, personalized.durationSeconds)
        assertTrue(personalized.basisLabel.contains("5'00\""))
    }
}
