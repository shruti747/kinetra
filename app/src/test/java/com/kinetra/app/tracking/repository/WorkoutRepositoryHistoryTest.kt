package com.kinetra.app.tracking.repository

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.wearable.WearableBrand
import org.junit.Assert.*
import org.junit.Test

class WorkoutRepositoryHistoryTest {

    @Test
    fun `parseWorkoutsJson safely handles null blank and invalid json`() {
        assertTrue(WorkoutRepository.parseWorkoutsJson(null).isEmpty())
        assertTrue(WorkoutRepository.parseWorkoutsJson("").isEmpty())
        assertTrue(WorkoutRepository.parseWorkoutsJson("null").isEmpty())
        assertTrue(WorkoutRepository.parseWorkoutsJson("{corrupted-json").isEmpty())
    }

    @Test
    fun `parseWorkoutsJson sanitizes legacy sessions with missing enum or string fields`() {
        val legacyJson = """
            [
              null,
              {
                "id": "legacy_1",
                "activityType": "UNKNOWN_LEGACY_TYPE",
                "startTimeMillis": 1700000000000,
                "endTimeMillis": 1700000600000,
                "durationSeconds": 600,
                "distanceMeters": 1500.0,
                "caloriesBurned": 95
              },
              {
                "id": "hc_1",
                "activityType": "WALKING",
                "startTimeMillis": 1700001000000,
                "endTimeMillis": 1700002000000,
                "durationSeconds": 1000,
                "distanceMeters": 1200.0,
                "averagePaceFormatted": "13'53\"",
                "caloriesBurned": 80,
                "sourceType": "health_connect_import",
                "healthConnectSourceLabel": "Fastrack Smart",
                "hasDistanceMetric": true
              }
            ]
        """.trimIndent()

        val parsed = WorkoutRepository.parseWorkoutsJson(legacyJson)
        assertEquals(2, parsed.size)

        val legacy = parsed[0]
        assertEquals("legacy_1", legacy.id)
        assertEquals(ActivityType.GENERAL_WORKOUT, legacy.activityType)
        assertEquals(WearableBrand.PHONE_FALLBACK, legacy.wearableBrand)
        assertEquals("--'--\"", legacy.averagePaceFormatted)
        assertNotNull(legacy.routeCoordinates)
        assertTrue(legacy.routeCoordinates.isEmpty())
        assertEquals("gps_estimate", legacy.sourceType)

        val hc = parsed[1]
        assertEquals(ActivityType.WALKING, hc.activityType)
        assertEquals("health_connect_import", hc.sourceType)
        assertEquals("Fastrack Smart", hc.healthConnectSourceLabel)
        assertEquals("13'53\"", hc.averagePaceFormatted)
    }
}
