package com.kinetra.app.ui.home

import com.kinetra.app.wearable.healthconnect.DailyStepSummary
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class HomeStepsProgressTest {

    @Before
    fun setUp() {
        DailyStepGoalManager.resetForTesting()
    }

    @Test
    fun `resolveSundayToSaturdayWeekWindows produces exact S M T W T F S order and future flags`() {
        // Wednesday 2026-12-09 12:30 IST
        val zone = ZoneId.of("Asia/Kolkata")
        val wednesday = ZonedDateTime.of(2026, 12, 9, 12, 30, 0, 0, zone).toInstant()

        val week = HealthConnectSyncEngine.resolveSundayToSaturdayWeekWindows(wednesday, zone)
        assertEquals(7, week.size)
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), week.map { it.dayInitial })
        assertEquals(
            listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"),
            week.map { it.dayName }
        )

        // Sun-Tue past, Wed today, Thu-Sat future
        assertFalse(week[0].isToday)
        assertFalse(week[0].isFuture)
        assertNotNull(week[0].window)
        assertEquals("2026-12-06", week[0].dateIso)

        assertTrue(week[3].isToday)
        assertFalse(week[3].isFuture)
        assertNotNull(week[3].window)
        assertEquals("2026-12-09", week[3].dateIso)

        assertFalse(week[4].isToday)
        assertTrue(week[4].isFuture)
        assertNull(week[4].window)
        assertTrue(week[6].isFuture)
        assertNull(week[6].window)
    }

    @Test
    fun `computeStepGoalProgress calculates percentage fraction and remaining steps`() {
        val zero = HealthConnectSyncEngine.computeStepGoalProgress(0L, 5000)
        assertEquals(0, zero.percentage)
        assertEquals(5000L, zero.remainingSteps)
        assertFalse(zero.isGoalReached)

        val partial = HealthConnectSyncEngine.computeStepGoalProgress(6240L, 8000)
        assertEquals(78, partial.percentage)
        assertEquals(1760L, partial.remainingSteps)
        assertFalse(partial.isGoalReached)

        val reached = HealthConnectSyncEngine.computeStepGoalProgress(9200L, 8000)
        assertEquals(115, reached.percentage)
        assertEquals(1.0f, reached.fraction, 0.001f)
        assertEquals(0L, reached.remainingSteps)
        assertTrue(reached.isGoalReached)
    }

    @Test
    fun `resolveMaroonIntensityLevel scales dynamically relative to daily goal`() {
        assertEquals(0, HealthConnectSyncEngine.resolveMaroonIntensityLevel(null, 5000))
        assertEquals(0, HealthConnectSyncEngine.resolveMaroonIntensityLevel(0L, 5000))
        assertEquals(1, HealthConnectSyncEngine.resolveMaroonIntensityLevel(800L, 5000))   // 16% -> very light
        assertEquals(2, HealthConnectSyncEngine.resolveMaroonIntensityLevel(2000L, 5000))  // 40% -> medium-light
        assertEquals(3, HealthConnectSyncEngine.resolveMaroonIntensityLevel(4000L, 5000))  // 80% -> medium
        assertEquals(4, HealthConnectSyncEngine.resolveMaroonIntensityLevel(5500L, 5000))  // 110% -> deep burgundy
    }

    @Test
    fun `DailyStepGoalManager defaults to 5000 and validates custom goals`() {
        assertEquals(5000, DailyStepGoalManager.dailyStepGoal.value)
        assertFalse(DailyStepGoalManager.updateGoal(500))
        assertEquals(5000, DailyStepGoalManager.dailyStepGoal.value)

        assertTrue(DailyStepGoalManager.updateGoal(8000))
        assertEquals(8000, DailyStepGoalManager.dailyStepGoal.value)
    }

    @Test
    fun `defaultSelectedDayIso selects today by default and buildSelectedDayStepDetail handles zero and recorded days`() {
        val sundayZero = DailyStepSummary("S", "Sunday", "2026-12-06", steps = 0L, isToday = false, isFuture = false)
        val wednesdayToday = DailyStepSummary("W", "Wednesday", "2026-12-09", steps = 6240L, isToday = true, isFuture = false)
        val fridayFuture = DailyStepSummary("F", "Friday", "2026-12-11", steps = null, isToday = false, isFuture = true)

        assertEquals("2026-12-09", HealthConnectSyncEngine.defaultSelectedDayIso(listOf(sundayZero, wednesdayToday, fridayFuture)))

        val zeroDetail = HealthConnectSyncEngine.buildSelectedDayStepDetail(sundayZero, 8000)
        assertEquals("0 steps recorded", zeroDetail.stepsText)
        assertEquals("0% of daily goal", zeroDetail.goalPercentageText)
        assertFalse(zeroDetail.hasRecordedSteps)
        assertTrue(zeroDetail.fullDayAndDate.contains("Sunday"))

        val recordedDetail = HealthConnectSyncEngine.buildSelectedDayStepDetail(wednesdayToday, 8000)
        assertTrue(recordedDetail.stepsText.contains("6,240"))
        assertEquals("78% of daily goal", recordedDetail.goalPercentageText)
        assertTrue(recordedDetail.hasRecordedSteps)
        assertTrue(recordedDetail.fullDayAndDate.contains("Wednesday"))

        val futureDetail = HealthConnectSyncEngine.buildSelectedDayStepDetail(fridayFuture, 8000)
        assertEquals("Upcoming day — no steps recorded", futureDetail.stepsText)
        assertFalse(futureDetail.hasRecordedSteps)
    }
}
