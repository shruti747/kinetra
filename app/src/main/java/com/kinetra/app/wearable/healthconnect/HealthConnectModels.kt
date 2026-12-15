package com.kinetra.app.wearable.healthconnect

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.wearable.WearableBrand
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.min

enum class HealthConnectAvailabilityState {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE
}

/**
 * Status representation of Android Health Connect system integration.
 */
data class HealthConnectStatus(
    val isAvailable: Boolean,
    val hasAllPermissions: Boolean,
    val grantedPermissions: List<String>,
    val missingPermissions: List<String>,
    val statusMessage: String,
    val availabilityState: HealthConnectAvailabilityState = if (isAvailable) {
        HealthConnectAvailabilityState.AVAILABLE
    } else {
        HealthConnectAvailabilityState.UNAVAILABLE
    },
    val permissionStatusLabel: String = when {
        !isAvailable -> "Health Connect unavailable"
        hasAllPermissions -> "Health Connect access granted"
        grantedPermissions.isNotEmpty() -> "Partial access (${grantedPermissions.size}/${grantedPermissions.size + missingPermissions.size})"
        else -> "Permissions not granted"
    },
    val requiresUpdate: Boolean = availabilityState == HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED
)

data class HealthConnectDataSourceInfo(
    val packageName: String,
    val displayName: String,
    val recordCount: Int = 0,
    val hasImportedRecords: Boolean = recordCount > 0,
    val isInstalledOnDevice: Boolean = false
)

data class ImportedHealthConnectWorkout(
    val externalRecordId: String,
    val title: String,
    val activityType: ActivityType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Double? = null,
    val caloriesBurned: Int? = null,
    val averageHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val minHeartRate: Int? = null,
    val heartRateSampleCount: Int = 0,
    val steps: Int? = null,
    val averageSpeedKmh: Float? = null,
    val sourcePackageName: String,
    val sourceDisplayName: String,
    val importedAtMillis: Long = System.currentTimeMillis(),
    val enrichedExistingSessionId: String? = null
)

data class DailyStepSummary(
    val dayInitial: String, // S, M, T, W, T, F, S
    val dayName: String,
    val dateIso: String,
    val steps: Long?, // null for future days or missing permission/unavailable
    val isToday: Boolean = false,
    val isFuture: Boolean = false
)

data class WeekDayWindow(
    val dayInitial: String,
    val dayName: String,
    val dateIso: String,
    val window: ValidatedTimeWindow?, // null when isFuture == true
    val isToday: Boolean,
    val isFuture: Boolean
)

data class StepGoalProgress(
    val stepsToday: Long,
    val dailyGoal: Int,
    val percentage: Int,
    val fraction: Float,
    val remainingSteps: Long,
    val isGoalReached: Boolean
)

data class SelectedDayStepDetail(
    val fullDayAndDate: String,
    val stepsText: String,
    val goalPercentageText: String,
    val percentage: Int,
    val hasRecordedSteps: Boolean
)

data class HealthConnectSyncState(
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val lastSyncMessage: String? = null,
    val lastSyncHadError: Boolean = false,
    val importedWorkouts: List<ImportedHealthConnectWorkout> = emptyList(),
    val detectedSources: List<HealthConnectDataSourceInfo> = emptyList(),
    val totalRecordsScanned: Int = 0,
    val lastImportedCount: Int = 0,
    val lastEnrichedCount: Int = 0,
    val lastSkippedDuplicatesCount: Int = 0,
    val latestHeartRateBpm: Int? = null,
    val latestHeartRateSource: String? = null,
    val latestHeartRateTimeMillis: Long? = null,
    val todayStepsTotal: Long? = null,
    val todayStepsSource: String? = null,
    val todayDistanceMeters: Double? = null,
    val todayDistanceSource: String? = null,
    val recentStepsTotal: Long? = null,
    val recentStepsSource: String? = null,
    val weeklySteps: List<DailyStepSummary> = emptyList()
)

data class WorkoutMergeResult(
    val mergedWorkouts: List<WorkoutSession>,
    val updatedImportedWorkouts: List<ImportedHealthConnectWorkout>,
    val newlyAddedCount: Int,
    val enrichedExistingCount: Int,
    val skippedDuplicatesCount: Int
)

data class ValidatedTimeWindow(
    val start: Instant,
    val end: Instant
) {
    init {
        require(start.isBefore(end)) { "startTime must be before endTime." }
    }
}

data class IsolatedReadResult<T>(
    val records: List<T>,
    val skippedWindowsCount: Int,
    val firstErrorMessage: String?,
    val readAttempts: Int
)

/**
 * Pure Kotlin/JVM engine for Health Connect activity mapping, overlapping Phone-GPS
 * deduplication, time-range validation, bounded malformed-record isolation, and duplicate prevention.
 */
object HealthConnectSyncEngine {

    /**
     * Reads [start, end] via [fetchWindow]. If Health Connect throws a malformed-record
     * IllegalArgumentException (such as "startTime must be before endTime."), splits the window
     * in half down to [minWindowMillis] (capped at [maxReadAttempts]) so valid records in
     * unaffected periods and sources are preserved while still reporting skipped windows.
     */
    suspend fun <T> readWithWindowIsolation(
        start: Instant,
        end: Instant,
        minWindowMillis: Long = 60 * 60 * 1000L, // 1 hour minimum bucket
        maxReadAttempts: Int = 40,
        fetchWindow: suspend (Instant, Instant) -> List<T>
    ): IsolatedReadResult<T> {
        val initial = ensureValidTimeWindow(start, end)
        val collected = mutableListOf<T>()
        var skippedWindows = 0
        var firstError: String? = null
        var attempts = 0

        suspend fun visit(winStart: Instant, winEnd: Instant) {
            if (!winStart.isBefore(winEnd)) return
            if (attempts >= maxReadAttempts) {
                skippedWindows++
                return
            }
            attempts++
            try {
                collected.addAll(fetchWindow(winStart, winEnd))
            } catch (sec: SecurityException) {
                throw sec
            } catch (e: IllegalArgumentException) {
                if (firstError == null) {
                    firstError = e.message ?: e.javaClass.simpleName
                }
                val spanMillis = java.time.Duration.between(winStart, winEnd).toMillis()
                if (spanMillis <= minWindowMillis || attempts >= maxReadAttempts) {
                    skippedWindows++
                    return
                }
                val mid = winStart.plusMillis(spanMillis / 2L).truncatedTo(ChronoUnit.MILLIS)
                if (!winStart.isBefore(mid) || !mid.isBefore(winEnd)) {
                    skippedWindows++
                    return
                }
                visit(winStart, mid)
                visit(mid, winEnd)
            }
        }

        visit(initial.start, initial.end)
        return IsolatedReadResult(
            records = collected,
            skippedWindowsCount = skippedWindows,
            firstErrorMessage = firstError,
            readAttempts = attempts
        )
    }

    /**
     * Validates a query window immediately before calling Health Connect APIs,
     * throwing a contextual error naming [queryName] if start is not strictly before end.
     */
    fun validateQueryWindow(
        queryName: String,
        start: Instant,
        end: Instant,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ValidatedTimeWindow {
        require(start.isBefore(end)) {
            "$queryName invalid time window: start ($start) must be before end ($end) [zone=${zoneId.id}]."
        }
        return ValidatedTimeWindow(start, end)
    }

    /**
     * Resolves the 7 calendar days of the current week in exact Sunday -> Saturday order
     * using the device's local [zoneId]. Future days have `window = null` and `isFuture = true`.
     */
    fun resolveSundayToSaturdayWeekWindows(
        now: Instant,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<WeekDayWindow> {
        val today = now.atZone(zoneId).toLocalDate()
        val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val labels = listOf(
            "S" to "Sunday",
            "M" to "Monday",
            "T" to "Tuesday",
            "W" to "Wednesday",
            "T" to "Thursday",
            "F" to "Friday",
            "S" to "Saturday"
        )
        return labels.mapIndexed { offset, (initial, name) ->
            val date = sunday.plusDays(offset.toLong())
            val isToday = date == today
            val isFuture = date.isAfter(today)
            val window = when {
                isFuture -> null
                isToday -> {
                    val dayStart = date.atStartOfDay(zoneId).toInstant()
                    ensureValidTimeWindow(dayStart, now)
                }
                else -> {
                    val dayStart = date.atStartOfDay(zoneId).toInstant()
                    val dayEnd = date.plusDays(1).atStartOfDay(zoneId).toInstant()
                    ensureValidTimeWindow(dayStart, dayEnd)
                }
            }
            WeekDayWindow(
                dayInitial = initial,
                dayName = name,
                dateIso = date.toString(),
                window = window,
                isToday = isToday,
                isFuture = isFuture
            )
        }
    }

    fun computeStepGoalProgress(stepsToday: Long?, dailyGoal: Int): StepGoalProgress {
        val safeGoal = dailyGoal.coerceAtLeast(1)
        val safeSteps = (stepsToday ?: 0L).coerceAtLeast(0L)
        val rawFraction = safeSteps.toFloat() / safeGoal.toFloat()
        val clampedFraction = rawFraction.coerceIn(0f, 1f)
        val pct = (rawFraction * 100f).toInt().coerceIn(0, 999)
        val remaining = (safeGoal.toLong() - safeSteps).coerceAtLeast(0L)
        return StepGoalProgress(
            stepsToday = safeSteps,
            dailyGoal = safeGoal,
            percentage = pct,
            fraction = clampedFraction,
            remainingSteps = remaining,
            isGoalReached = safeSteps >= safeGoal
        )
    }

    /**
     * Maps actual daily step count relative to [dailyGoal] to a maroon intensity tier:
     * 0 = no/future data (0 steps), 1 = very light (<25%), 2 = medium-light (25-59%),
     * 3 = medium (60-99%), 4 = deep burgundy (>=100%).
     */
    fun resolveMaroonIntensityLevel(steps: Long?, dailyGoal: Int): Int {
        if (steps == null || steps <= 0L) return 0
        val ratio = steps.toDouble() / dailyGoal.coerceAtLeast(1).toDouble()
        return when {
            ratio >= 1.0 -> 4
            ratio >= 0.60 -> 3
            ratio >= 0.25 -> 2
            else -> 1
        }
    }

    fun defaultSelectedDayIso(days: List<DailyStepSummary>): String? =
        days.firstOrNull { it.isToday }?.dateIso ?: days.firstOrNull()?.dateIso

    fun buildSelectedDayStepDetail(day: DailyStepSummary, dailyGoal: Int): SelectedDayStepDetail {
        val formattedDate = try {
            val localDate = java.time.LocalDate.parse(day.dateIso)
            val formatter = java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", java.util.Locale.getDefault())
            localDate.format(formatter)
        } catch (_: Exception) {
            day.dayName
        }

        val numFmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale.getDefault())
        val safeGoal = dailyGoal.coerceAtLeast(1)

        return when {
            day.isFuture -> SelectedDayStepDetail(
                fullDayAndDate = formattedDate,
                stepsText = "Upcoming day — no steps recorded",
                goalPercentageText = "0% of daily goal",
                percentage = 0,
                hasRecordedSteps = false
            )
            day.steps == null -> SelectedDayStepDetail(
                fullDayAndDate = formattedDate,
                stepsText = "0 steps recorded",
                goalPercentageText = "0% of daily goal",
                percentage = 0,
                hasRecordedSteps = false
            )
            day.steps <= 0L -> SelectedDayStepDetail(
                fullDayAndDate = formattedDate,
                stepsText = "0 steps recorded",
                goalPercentageText = "0% of daily goal",
                percentage = 0,
                hasRecordedSteps = false
            )
            else -> {
                val pct = ((day.steps.toDouble() / safeGoal.toDouble()) * 100.0).toInt().coerceIn(0, 999)
                SelectedDayStepDetail(
                    fullDayAndDate = formattedDate,
                    stepsText = "${numFmt.format(day.steps)} steps",
                    goalPercentageText = "$pct% of daily goal",
                    percentage = pct,
                    hasRecordedSteps = true
                )
            }
        }
    }

    /**
     * Ensures [start] is strictly before [end] at millisecond precision so Health Connect
     * TimeRangeFilter.between(start, end) never receives equal or reversed timestamps.
     */
    fun ensureValidTimeWindow(start: Instant, end: Instant): ValidatedTimeWindow {
        val s = start.truncatedTo(ChronoUnit.MILLIS)
        val e = end.truncatedTo(ChronoUnit.MILLIS)
        return when {
            s.isBefore(e) -> ValidatedTimeWindow(s, e)
            s == e -> ValidatedTimeWindow(s, s.plusMillis(1L))
            else -> ValidatedTimeWindow(e, s)
        }
    }

    /**
     * Builds a strictly valid lookback window ending at [now].
     */
    fun resolveLookbackWindow(
        now: Instant = Instant.now(),
        lookbackDays: Long = 30L
    ): ValidatedTimeWindow {
        val safeDays = lookbackDays.coerceAtLeast(1L)
        val safeEnd = now.truncatedTo(ChronoUnit.MILLIS)
        val safeStart = safeEnd.minus(safeDays, ChronoUnit.DAYS)
        return ensureValidTimeWindow(safeStart, safeEnd)
    }

    /**
     * Builds today's local-timezone window from 00:00:00.000 to [now], handling exact midnight
     * where start == now by advancing end by 1 ms.
     */
    fun resolveTodayWindow(
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ValidatedTimeWindow {
        val safeEnd = now.truncatedTo(ChronoUnit.MILLIS)
        val todayStart = safeEnd.atZone(zoneId).toLocalDate().atStartOfDay(zoneId).toInstant()
        return ensureValidTimeWindow(todayStart, safeEnd)
    }

    /**
     * Maps Health Connect ExerciseSessionRecord exerciseType constants cleanly to KINETRA ActivityType.
     */
    fun mapExerciseType(hcExerciseType: Int): ActivityType = when (hcExerciseType) {
        // Running & Jogging (56 = RUNNING, 57 = RUNNING_TREADMILL)
        56 -> ActivityType.RUNNING
        57 -> ActivityType.INDOOR_WORKOUT
        // Walking & Hiking (79 = WALKING, 37 = HIKING)
        79, 37 -> ActivityType.WALKING
        // Cycling (8 = BIKING, 9 = BIKING_STATIONARY)
        8 -> ActivityType.CYCLING
        9 -> ActivityType.INDOOR_WORKOUT
        // Swimming (74 = SWIMMING_OPEN_WATER, 75 = SWIMMING_POOL)
        74, 75 -> ActivityType.SWIMMING
        else -> ActivityType.GENERAL_WORKOUT
    }

    /**
     * Resolves well-known smartwatch/companion package names cleanly even without package queries.
     */
    fun fallbackSourceDisplayName(packageName: String): String {
        val normalized = packageName.lowercase()
        return when {
            normalized.contains("fastrack") || normalized.contains("titan") -> "Fastrack Smart"
            normalized == "com.google.android.apps.fitness" -> "Google Fit"
            normalized == "com.huawei.health" -> "Huawei Health"
            normalized == "com.sec.android.app.shealth" -> "Samsung Health"
            normalized.contains("garmin") -> "Garmin Connect"
            normalized.contains("huami") || normalized.contains("zepp") -> "Zepp / Amazfit"
            normalized == "com.mi.health" -> "Mi Fitness"
            normalized.contains("heytap.health") || normalized.contains("oneplus.health") -> "HeyTap / OnePlus Health"
            normalized == "android" || normalized.startsWith("com.android.") || normalized == "com.google.android.gms" -> "Phone Sensors"
            normalized == "com.kinetra.app" -> "KINETRA"
            else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { packageName }
        }
    }

    /**
     * Finds an existing KINETRA Phone-GPS / manual workout that overlaps the same exercise session
     * so watch data enriches the workout rather than creating a duplicate entry.
     */
    fun findOverlappingLocalWorkout(
        imported: ImportedHealthConnectWorkout,
        existingWorkouts: List<WorkoutSession>
    ): WorkoutSession? {
        val impStart = imported.startTimeMillis
        val impEnd = max(imported.endTimeMillis, impStart + 1_000L)
        val impDur = max(1_000L, impEnd - impStart)

        return existingWorkouts.firstOrNull { local ->
            if (local.sourceType == "health_connect_import") return@firstOrNull false
            if (local.externalHealthConnectId == imported.externalRecordId) return@firstOrNull true

            val locStart = local.startTimeMillis
            val locEnd = max(local.endTimeMillis, locStart + 1_000L)
            val locDur = max(1_000L, locEnd - locStart)

            val overlapStart = max(impStart, locStart)
            val overlapEnd = min(impEnd, locEnd)
            val overlapMs = max(0L, overlapEnd - overlapStart)
            val shorterDur = min(impDur, locDur)

            val overlapRatio = overlapMs.toDouble() / shorterDur.toDouble()
            val startsNearEachOther = kotlin.math.abs(impStart - locStart) <= 10 * 60 * 1000L &&
                kotlin.math.abs(impEnd - locEnd) <= 15 * 60 * 1000L

            val activityCompatible = local.activityType == imported.activityType ||
                (local.activityType == ActivityType.RUNNING && imported.activityType == ActivityType.INDOOR_WORKOUT) ||
                (local.activityType == ActivityType.WALKING && imported.activityType == ActivityType.RUNNING)

            activityCompatible && (overlapRatio >= 0.45 || startsNearEachOther)
        }
    }

    /**
     * Merges imported Health Connect workouts into existing local KINETRA workouts:
     * - Skips already-imported `externalRecordId` records (idempotent re-sync).
     * - Enriches overlapping Phone-GPS workouts with watch HR/steps/calories locally without duplicating rows.
     * - Inserts standalone Health Connect sessions with `sourceType = "health_connect_import"` and `isSyncedToBackend = false`.
     */
    fun mergeIntoLocalWorkouts(
        importedSessions: List<ImportedHealthConnectWorkout>,
        existingWorkouts: List<WorkoutSession>
    ): WorkoutMergeResult {
        val mutableList = existingWorkouts.toMutableList()
        val updatedImports = mutableListOf<ImportedHealthConnectWorkout>()
        var added = 0
        var enriched = 0
        var skippedDuplicates = 0

        for (imp in importedSessions) {
            // 1. Exact Health Connect metadata.id duplicate guard
            val alreadyImported = mutableList.any { it.externalHealthConnectId == imp.externalRecordId }
            if (alreadyImported) {
                skippedDuplicates++
                updatedImports.add(imp)
                continue
            }

            // 2. Same-session Phone GPS + Smartwatch overlap guard
            val overlapTargetIndex = mutableList.indexOfFirst { local ->
                findOverlappingLocalWorkout(imp, listOf(local)) != null
            }

            if (overlapTargetIndex >= 0) {
                val existing = mutableList[overlapTargetIndex]
                val enrichedSession = existing.copy(
                    averageHeartRate = existing.averageHeartRate ?: imp.averageHeartRate,
                    maxHeartRate = existing.maxHeartRate ?: imp.maxHeartRate,
                    steps = existing.steps ?: imp.steps,
                    caloriesBurned = if (existing.caloriesBurned <= 0 && imp.caloriesBurned != null) {
                        imp.caloriesBurned
                    } else {
                        existing.caloriesBurned
                    },
                    externalHealthConnectId = existing.externalHealthConnectId ?: imp.externalRecordId,
                    healthConnectSourceLabel = imp.sourceDisplayName,
                    enrichedFromHealthConnect = true
                )
                mutableList[overlapTargetIndex] = enrichedSession
                enriched++
                updatedImports.add(imp.copy(enrichedExistingSessionId = existing.id))
                continue
            }

            // 3. Insert new local-only imported Health Connect workout
            val dist = imp.distanceMeters ?: 0.0
            val durSec = imp.durationSeconds.coerceAtLeast(1L)
            val paceFormatted = if (dist >= 20.0 && durSec > 0L) {
                val secPerKm = (durSec / (dist / 1000.0)).toInt()
                if (secPerKm in 1..3600) {
                    String.format(java.util.Locale.US, "%d'%02d\"", secPerKm / 60, secPerKm % 60)
                } else {
                    "--'--\""
                }
            } else {
                "--'--\""
            }
            val speedKmh = imp.averageSpeedKmh ?: if (dist >= 20.0 && durSec > 0L) {
                ((dist / 1000.0) / (durSec / 3600.0)).toFloat()
            } else {
                0f
            }

            val newSession = WorkoutSession(
                id = "hc_${imp.externalRecordId.take(24)}",
                activityType = imp.activityType,
                startTimeMillis = imp.startTimeMillis,
                endTimeMillis = imp.endTimeMillis,
                durationSeconds = durSec,
                distanceMeters = dist,
                averageSpeedKmh = speedKmh,
                averagePaceFormatted = paceFormatted,
                caloriesBurned = imp.caloriesBurned ?: 0,
                averageHeartRate = imp.averageHeartRate,
                maxHeartRate = imp.maxHeartRate,
                routeCoordinates = emptyList(),
                wearableBrand = inferWearableBrand(imp.sourcePackageName),
                isSyncedToBackend = false, // Strict privacy rule: never auto-upload health imports
                steps = imp.steps,
                sourceType = "health_connect_import",
                externalHealthConnectId = imp.externalRecordId,
                healthConnectSourceLabel = imp.sourceDisplayName,
                enrichedFromHealthConnect = false,
                hasDistanceMetric = imp.distanceMeters != null && imp.distanceMeters > 0.0
            )
            mutableList.add(newSession)
            added++
            updatedImports.add(imp)
        }

        val sorted = mutableList.sortedByDescending { it.startTimeMillis }
        return WorkoutMergeResult(
            mergedWorkouts = sorted,
            updatedImportedWorkouts = updatedImports.sortedByDescending { it.startTimeMillis },
            newlyAddedCount = added,
            enrichedExistingCount = enriched,
            skippedDuplicatesCount = skippedDuplicates
        )
    }

    private fun inferWearableBrand(packageName: String): WearableBrand {
        val low = packageName.lowercase()
        return when {
            low.contains("huawei") -> WearableBrand.HUAWEI
            low.contains("shealth") -> WearableBrand.SAMSUNG
            low.contains("garmin") -> WearableBrand.GARMIN
            low.contains("huami") || low.contains("zepp") -> WearableBrand.AMAZFIT
            else -> WearableBrand.GENERIC_BLE
        }
    }
}
