package com.kinetra.app.wearable.healthconnect

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.wearable.WearableBrand
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class HealthConnectIntegrationTest {

    @Test
    fun readPermissionsAreStrictlyReadOnlyAndMatchRequiredScopes() {
        val perms = HealthConnectManager.READ_PERMISSIONS
        assertEquals(6, perms.size)
        assertTrue(perms.contains("android.permission.health.READ_EXERCISE"))
        assertTrue(perms.contains("android.permission.health.READ_HEART_RATE"))
        assertTrue(perms.contains("android.permission.health.READ_STEPS"))
        assertTrue(perms.contains("android.permission.health.READ_DISTANCE"))
        assertTrue(perms.contains("android.permission.health.READ_TOTAL_CALORIES_BURNED"))
        assertTrue(perms.contains("android.permission.health.READ_SPEED"))
        assertTrue(perms.none { it.contains("WRITE_") })
        assertTrue(perms.none { it.contains("BACKGROUND") })
    }

    @Test
    fun sourceDisplayNameRecognizesFastrackAndGoogleFit() {
        assertEquals("Fastrack Smart", HealthConnectSyncEngine.fallbackSourceDisplayName("com.fastrack.smart"))
        assertEquals("Fastrack Smart", HealthConnectSyncEngine.fallbackSourceDisplayName("com.titan.smartworld"))
        assertEquals("Google Fit", HealthConnectSyncEngine.fallbackSourceDisplayName("com.google.android.apps.fitness"))
    }

    @Test
    fun mapsExerciseTypesToKinetraActivitiesCleanly() {
        assertEquals(ActivityType.RUNNING, HealthConnectSyncEngine.mapExerciseType(56))
        assertEquals(ActivityType.WALKING, HealthConnectSyncEngine.mapExerciseType(79))
        assertEquals(ActivityType.CYCLING, HealthConnectSyncEngine.mapExerciseType(8))
        assertEquals(ActivityType.SWIMMING, HealthConnectSyncEngine.mapExerciseType(75))
        assertEquals(ActivityType.GENERAL_WORKOUT, HealthConnectSyncEngine.mapExerciseType(999))
    }

    @Test
    fun importsGenuineWatchWorkoutLocallyWithoutFabricatingMissingMetrics() {
        val watchWorkout = ImportedHealthConnectWorkout(
            externalRecordId = "hc_rec_1001",
            title = "Evening Walk",
            activityType = ActivityType.WALKING,
            startTimeMillis = 1_700_000_000_000L,
            endTimeMillis = 1_700_001_800_000L, // 30 min
            durationSeconds = 1800L,
            distanceMeters = null, // missing distance from watch
            caloriesBurned = null, // missing calories
            averageHeartRate = 118,
            maxHeartRate = 136,
            steps = 3210,
            sourcePackageName = "com.fastrack.smart",
            sourceDisplayName = "Fastrack Smart"
        )

        val result = HealthConnectSyncEngine.mergeIntoLocalWorkouts(
            importedSessions = listOf(watchWorkout),
            existingWorkouts = emptyList()
        )

        assertEquals(1, result.newlyAddedCount)
        assertEquals(0, result.enrichedExistingCount)
        assertEquals(0, result.skippedDuplicatesCount)
        assertEquals(1, result.mergedWorkouts.size)

        val saved = result.mergedWorkouts.first()
        assertEquals("health_connect_import", saved.sourceType)
        assertFalse(saved.isSyncedToBackend)
        assertFalse(saved.hasDistanceMetric)
        assertEquals(0.0, saved.distanceMeters, 0.001)
        assertEquals(0, saved.caloriesBurned)
        assertEquals(118, saved.averageHeartRate)
        assertEquals(136, saved.maxHeartRate)
        assertEquals(3210, saved.steps)
        assertEquals("Fastrack Smart", saved.healthConnectSourceLabel)
    }

    @Test
    fun preventsDuplicateImportWhenReSyncingSameExternalRecordId() {
        val watchWorkout = ImportedHealthConnectWorkout(
            externalRecordId = "hc_rec_dup_01",
            title = "Morning Run",
            activityType = ActivityType.RUNNING,
            startTimeMillis = 1_700_010_000_000L,
            endTimeMillis = 1_700_011_800_000L,
            durationSeconds = 1800L,
            distanceMeters = 5000.0,
            caloriesBurned = 340,
            averageHeartRate = 152,
            maxHeartRate = 171,
            steps = 4900,
            sourcePackageName = "com.fastrack.smart",
            sourceDisplayName = "Fastrack Smart"
        )

        val firstSync = HealthConnectSyncEngine.mergeIntoLocalWorkouts(listOf(watchWorkout), emptyList())
        assertEquals(1, firstSync.newlyAddedCount)

        val secondSync = HealthConnectSyncEngine.mergeIntoLocalWorkouts(
            listOf(watchWorkout),
            firstSync.mergedWorkouts
        )
        assertEquals(0, secondSync.newlyAddedCount)
        assertEquals(0, secondSync.enrichedExistingCount)
        assertEquals(1, secondSync.skippedDuplicatesCount)
        assertEquals(1, secondSync.mergedWorkouts.size)
    }

    @Test
    fun preventsDoubleEntryWhenPhoneGpsAndWatchRecordSameWorkoutSession() {
        val phoneGpsRun = WorkoutSession(
            id = "wk_phone_1",
            activityType = ActivityType.RUNNING,
            startTimeMillis = 1_700_050_000_000L,
            endTimeMillis = 1_700_051_800_000L, // 30 min run
            durationSeconds = 1800L,
            distanceMeters = 5240.0,
            averageSpeedKmh = 10.48f,
            averagePaceFormatted = "5'43\"",
            caloriesBurned = 360,
            averageHeartRate = null, // Phone GPS had no HR
            maxHeartRate = null,
            routeCoordinates = listOf(GpsPoint(51.5, -0.1), GpsPoint(51.52, -0.1)),
            wearableBrand = WearableBrand.PHONE_FALLBACK,
            isSyncedToBackend = true,
            steps = null,
            sourceType = "gps_estimate"
        )

        // Watch recorded almost the exact same run starting 45 seconds later
        val watchSameRun = ImportedHealthConnectWorkout(
            externalRecordId = "hc_fastrack_overlap",
            title = "Outdoor Run",
            activityType = ActivityType.RUNNING,
            startTimeMillis = 1_700_050_045_000L,
            endTimeMillis = 1_700_051_820_000L,
            durationSeconds = 1775L,
            distanceMeters = 5100.0,
            caloriesBurned = 350,
            averageHeartRate = 156,
            maxHeartRate = 174,
            steps = 5120,
            sourcePackageName = "com.fastrack.smart",
            sourceDisplayName = "Fastrack Smart"
        )

        val merged = HealthConnectSyncEngine.mergeIntoLocalWorkouts(
            importedSessions = listOf(watchSameRun),
            existingWorkouts = listOf(phoneGpsRun)
        )

        assertEquals(0, merged.newlyAddedCount)
        assertEquals(1, merged.enrichedExistingCount)
        assertEquals(1, merged.mergedWorkouts.size)

        val enriched = merged.mergedWorkouts.first()
        assertEquals("wk_phone_1", enriched.id)
        assertEquals("gps_estimate", enriched.sourceType)
        // Phone GPS distance & route preserved; watch HR & steps merged
        assertEquals(5240.0, enriched.distanceMeters, 0.1)
        assertEquals(2, enriched.routeCoordinates.size)
        assertEquals(156, enriched.averageHeartRate)
        assertEquals(174, enriched.maxHeartRate)
        assertEquals(5120, enriched.steps)
        assertTrue(enriched.enrichedFromHealthConnect)
        assertEquals("Fastrack Smart", enriched.healthConnectSourceLabel)
    }

    @Test
    fun emptyImportDatasetLeavesExistingWorkoutsUntouched() {
        val existing = WorkoutSession(
            id = "wk_1",
            activityType = ActivityType.CYCLING,
            startTimeMillis = 1_700_000_000_000L,
            endTimeMillis = 1_700_001_000_000L,
            durationSeconds = 1000L,
            distanceMeters = 6000.0,
            averageSpeedKmh = 21.6f,
            averagePaceFormatted = "2'46\"",
            caloriesBurned = 210
        )
        val res = HealthConnectSyncEngine.mergeIntoLocalWorkouts(emptyList(), listOf(existing))
        assertEquals(0, res.newlyAddedCount)
        assertEquals(0, res.enrichedExistingCount)
        assertEquals(0, res.skippedDuplicatesCount)
        assertEquals(1, res.mergedWorkouts.size)
        assertNull(res.mergedWorkouts.first().externalHealthConnectId)
    }

    @Test
    fun fallbackSourceDisplayNameRecognizesPhoneSensors() {
        assertEquals("Phone Sensors", HealthConnectSyncEngine.fallbackSourceDisplayName("android"))
        assertEquals("Phone Sensors", HealthConnectSyncEngine.fallbackSourceDisplayName("com.google.android.gms"))
        assertEquals("Mi Fitness", HealthConnectSyncEngine.fallbackSourceDisplayName("com.mi.health"))
    }

    @Test
    fun defaultSyncStateNeverProvidesMockHeartRateOrSteps() {
        val initial = HealthConnectSyncState()
        assertNull(initial.latestHeartRateBpm)
        assertNull(initial.latestHeartRateTimeMillis)
        assertNull(initial.latestHeartRateSource)
        assertNull(initial.todayStepsTotal)
        assertNull(initial.todayStepsSource)
        assertNull(initial.lastSyncedAtMillis)
    }

    @Test
    fun resolveLookbackWindowAlwaysProducesStartStrictlyBeforeEnd() {
        val now = Instant.parse("2026-12-08T03:15:00.123456Z")
        val normal = HealthConnectSyncEngine.resolveLookbackWindow(now, 30L)
        assertTrue(normal.start.isBefore(normal.end))

        val zeroDays = HealthConnectSyncEngine.resolveLookbackWindow(now, 0L)
        assertTrue(zeroDays.start.isBefore(zeroDays.end))

        val negativeDays = HealthConnectSyncEngine.resolveLookbackWindow(now, -7L)
        assertTrue(negativeDays.start.isBefore(negativeDays.end))
    }

    @Test
    fun resolveTodayWindowHandlesDaytimeAndExactMidnightSafely() {
        val zone = ZoneId.of("Asia/Kolkata")
        val daytime = ZonedDateTime.of(2026, 12, 8, 8, 45, 0, 0, zone).toInstant()
        val daytimeWindow = HealthConnectSyncEngine.resolveTodayWindow(daytime, zone)
        assertTrue(daytimeWindow.start.isBefore(daytimeWindow.end))
        assertEquals(
            ZonedDateTime.of(2026, 12, 8, 0, 0, 0, 0, zone).toInstant(),
            daytimeWindow.start
        )

        val exactMidnight = ZonedDateTime.of(2026, 12, 8, 0, 0, 0, 0, zone).toInstant()
        val midnightWindow = HealthConnectSyncEngine.resolveTodayWindow(exactMidnight, zone)
        assertTrue(midnightWindow.start.isBefore(midnightWindow.end))
    }

    @Test
    fun ensureValidTimeWindowHandlesEqualReversedAndSubMillisecondInstants() {
        val t = Instant.parse("2026-12-08T03:15:00.500Z")
        val equalWindow = HealthConnectSyncEngine.ensureValidTimeWindow(t, t)
        assertTrue(equalWindow.start.isBefore(equalWindow.end))

        val later = t.plusSeconds(60)
        val reversedWindow = HealthConnectSyncEngine.ensureValidTimeWindow(later, t)
        assertTrue(reversedWindow.start.isBefore(reversedWindow.end))
        assertEquals(t, reversedWindow.start)
        assertEquals(later, reversedWindow.end)

        val nanoPlus = t.plusNanos(500)
        val subMilliWindow = HealthConnectSyncEngine.ensureValidTimeWindow(t, nanoPlus)
        assertTrue(subMilliWindow.start.isBefore(subMilliWindow.end))
    }

    @Test
    fun validateQueryWindowReportsExactFailingQueryNameWhenInvalid() {
        val t = Instant.parse("2026-12-08T03:15:00Z")
        val zone = ZoneId.of("Asia/Kolkata")
        try {
            HealthConnectSyncEngine.validateQueryWindow("readRecords(StepsRecord)", t, t, zone)
            org.junit.Assert.fail("Expected IllegalArgumentException for equal timestamps")
        } catch (ex: IllegalArgumentException) {
            assertTrue(ex.message?.contains("readRecords(StepsRecord)") == true)
            assertTrue(ex.message?.contains("Asia/Kolkata") == true)
        }

        val valid = HealthConnectSyncEngine.validateQueryWindow("Aggregate(StepsRecord.COUNT_TOTAL)", t.minusSeconds(60), t, zone)
        assertTrue(valid.start.isBefore(valid.end))
    }

    @Test
    fun readWithWindowIsolationPreservesValidRecordsWhenOnePeriodHasMalformedRecord() = runBlocking {
        val start = Instant.parse("2026-12-01T00:00:00Z")
        val end = Instant.parse("2026-12-05T00:00:00Z")
        val malformedTime = Instant.parse("2026-12-02T12:30:00Z")

        val validRecordDay1 = "steps_day1_fastrack"
        val validRecordDay4 = "steps_day4_googlefit"

        val result = HealthConnectSyncEngine.readWithWindowIsolation(
            start = start,
            end = end,
            minWindowMillis = 12 * 60 * 60 * 1000L, // 12h bucket for fast deterministic test
            maxReadAttempts = 30
        ) { winStart, winEnd ->
            // Simulate Health Connect throwing when the queried window contains the malformed record
            if (!malformedTime.isBefore(winStart) && malformedTime.isBefore(winEnd)) {
                throw IllegalArgumentException("startTime must be before endTime.")
            }
            buildList {
                if (Instant.parse("2026-12-01T10:00:00Z") in winStart..winEnd) add(validRecordDay1)
                if (Instant.parse("2026-12-04T10:00:00Z") in winStart..winEnd) add(validRecordDay4)
            }
        }

        assertTrue(result.records.contains(validRecordDay1))
        assertTrue(result.records.contains(validRecordDay4))
        assertEquals(1, result.skippedWindowsCount)
        assertEquals("startTime must be before endTime.", result.firstErrorMessage)
    }

    @Test(expected = SecurityException::class)
    fun readWithWindowIsolationRethrowsSecurityExceptionImmediately() {
        runBlocking {
            val start = Instant.parse("2026-12-01T00:00:00Z")
            val end = Instant.parse("2026-12-05T00:00:00Z")
            HealthConnectSyncEngine.readWithWindowIsolation<String>(start, end) { _, _ ->
                throw SecurityException("Permission revoked")
            }
        }
    }
}
