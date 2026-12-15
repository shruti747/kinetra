package com.kinetra.app.wearable.healthconnect

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.reflect.KClass

data class HealthConnectReadPayload(
    val importedWorkouts: List<ImportedHealthConnectWorkout>,
    val detectedSources: List<HealthConnectDataSourceInfo>,
    val totalRecordsScanned: Int,
    val latestHeartRateBpm: Int?,
    val latestHeartRateSource: String?,
    val latestHeartRateTimeMillis: Long?,
    val todayStepsTotal: Long?,
    val todayStepsSource: String?,
    val todayDistanceMeters: Double? = null,
    val todayDistanceSource: String? = null,
    val recentStepsTotal: Long?,
    val recentStepsSource: String?,
    val weeklySteps: List<DailyStepSummary> = emptyList(),
    val queryWarnings: List<String> = emptyList()
)

/**
 * Official AndroidX Health Connect SDK coordinator for reading Fastrack Volt S1 (Fastrack Smart World),
 * Google Fit, and compatible companion fitness records on Android 8+ / Android 14+.
 *
 * Strictly READ-ONLY: requests zero WRITE permissions and zero background-read permissions.
 */
object HealthConnectManager {

    private const val TAG = "KinetraHealthConnect"
    const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

    private val knownCompanionPackages = listOf(
        "com.fastrack.smart",
        "com.titan.fastracksmart",
        "com.titan.smartworld",
        "com.fastrack.reflexworld",
        "com.google.android.apps.fitness",
        "com.huawei.health"
    )

    val READ_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(SpeedRecord::class)
    )

    // Preserved list property for existing callers
    val REQUIRED_PERMISSIONS: List<String> = READ_PERMISSIONS.toList()

    fun getAvailabilityState(context: Context): HealthConnectAvailabilityState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailabilityState.UNAVAILABLE
        }
        return try {
            when (HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PACKAGE)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailabilityState.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED
                else -> HealthConnectAvailabilityState.UNAVAILABLE
            }
        } catch (_: Throwable) {
            HealthConnectAvailabilityState.UNAVAILABLE
        }
    }

    fun isHealthConnectAvailable(context: Context): Boolean =
        getAvailabilityState(context) == HealthConnectAvailabilityState.AVAILABLE

    fun getClientOrNull(context: Context): HealthConnectClient? {
        if (!isHealthConnectAvailable(context)) return null
        return try {
            HealthConnectClient.getOrCreate(context.applicationContext)
        } catch (_: Throwable) {
            null
        }
    }

    fun createRequestPermissionsContract(): ActivityResultContract<Set<String>, Set<String>> {
        return PermissionController.createRequestPermissionResultContract()
    }

    /**
     * Synchronous quick availability check used by legacy callers before async permission query completes.
     */
    fun checkStatus(context: Context): HealthConnectStatus {
        val state = getAvailabilityState(context)
        return when (state) {
            HealthConnectAvailabilityState.UNAVAILABLE -> HealthConnectStatus(
                isAvailable = false,
                hasAllPermissions = false,
                grantedPermissions = emptyList(),
                missingPermissions = REQUIRED_PERMISSIONS,
                statusMessage = "Health Connect is not available on this Android version or device.",
                availabilityState = state,
                permissionStatusLabel = "Health Connect unavailable"
            )
            HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus(
                isAvailable = false,
                hasAllPermissions = false,
                grantedPermissions = emptyList(),
                missingPermissions = REQUIRED_PERMISSIONS,
                statusMessage = "Health Connect provider update required before syncing watch records.",
                availabilityState = state,
                permissionStatusLabel = "Provider update required"
            )
            HealthConnectAvailabilityState.AVAILABLE -> HealthConnectStatus(
                isAvailable = true,
                hasAllPermissions = false,
                grantedPermissions = emptyList(),
                missingPermissions = REQUIRED_PERMISSIONS,
                statusMessage = "Health Connect ready. Tap Connect Health Connect or Refresh Status to check granted permissions.",
                availabilityState = state,
                permissionStatusLabel = "Checking permissions…"
            )
        }
    }

    /**
     * Authoritative AndroidX Health Connect permission check using PermissionController.getGrantedPermissions().
     */
    suspend fun checkPermissionsStatus(context: Context): HealthConnectStatus = withContext(Dispatchers.IO) {
        val state = getAvailabilityState(context)
        if (state != HealthConnectAvailabilityState.AVAILABLE) {
            return@withContext checkStatus(context)
        }

        val client = getClientOrNull(context)
            ?: return@withContext checkStatus(context).copy(
                isAvailable = false,
                statusMessage = "Unable to initialize Health Connect SDK client."
            )

        return@withContext try {
            val grantedSet = client.permissionController.getGrantedPermissions()
            val granted = REQUIRED_PERMISSIONS.filter { it in grantedSet }
            val missing = REQUIRED_PERMISSIONS.filterNot { it in grantedSet }
            val allGranted = missing.isEmpty()

            val msg = when {
                allGranted -> "Health Connect access granted. Ready to sync workouts and heart rate from connected companion apps."
                granted.isNotEmpty() -> "Partial Health Connect access granted (${granted.size}/${REQUIRED_PERMISSIONS.size}). Grant all read permissions for complete workout metrics."
                else -> "Health Connect is available. Tap Connect Health Connect to authorize read access for workouts, heart rate, steps, distance, calories, and speed."
            }

            HealthConnectStatus(
                isAvailable = true,
                hasAllPermissions = allGranted,
                grantedPermissions = granted,
                missingPermissions = missing,
                statusMessage = msg,
                availabilityState = HealthConnectAvailabilityState.AVAILABLE,
                permissionStatusLabel = when {
                    allGranted -> "Health Connect access granted"
                    granted.isNotEmpty() -> "Partial access (${granted.size}/${REQUIRED_PERMISSIONS.size} granted)"
                    else -> "Permissions not granted"
                }
            )
        } catch (e: Exception) {
            HealthConnectStatus(
                isAvailable = true,
                hasAllPermissions = false,
                grantedPermissions = emptyList(),
                missingPermissions = REQUIRED_PERMISSIONS,
                statusMessage = e.localizedMessage ?: "Unable to query Health Connect permissions.",
                availabilityState = HealthConnectAvailabilityState.AVAILABLE,
                permissionStatusLabel = "Permission check failed"
            )
        }
    }

    /**
     * Reads all permitted Health Connect records from the past [lookbackDays] days, correlates biometric &
     * motion measurements to each ExerciseSessionRecord window, and identifies true originating apps.
     */
    suspend fun readFitnessData(
        context: Context,
        grantedPermissions: Set<String>,
        lookbackDays: Long = 30L
    ): HealthConnectReadPayload = withContext(Dispatchers.IO) {
        val client = getClientOrNull(context)
            ?: throw IllegalStateException("Health Connect SDK is not available.")

        if (grantedPermissions.none { it in READ_PERMISSIONS }) {
            throw SecurityException("No Health Connect read permissions granted.")
        }

        val now = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val lookbackWindow = HealthConnectSyncEngine.resolveLookbackWindow(now, lookbackDays)
        HealthConnectSyncEngine.validateQueryWindow(
            queryName = "LookbackReadRecords",
            start = lookbackWindow.start,
            end = lookbackWindow.end,
            zoneId = zoneId
        )
        val end = lookbackWindow.end

        val exPerm = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val hrPerm = HealthPermission.getReadPermission(HeartRateRecord::class)
        val stepsPerm = HealthPermission.getReadPermission(StepsRecord::class)
        val distPerm = HealthPermission.getReadPermission(DistanceRecord::class)
        val calPerm = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val speedPerm = HealthPermission.getReadPermission(SpeedRecord::class)

        val queryWarnings = mutableListOf<String>()

        val sessions = if (exPerm in grantedPermissions) {
            safeReadAllPages(client, ExerciseSessionRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()
        val hrRecords = if (hrPerm in grantedPermissions) {
            safeReadAllPages(client, HeartRateRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()
        val stepRecords = if (stepsPerm in grantedPermissions) {
            safeReadAllPages(client, StepsRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()
        val distRecords = if (distPerm in grantedPermissions) {
            safeReadAllPages(client, DistanceRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()
        val calRecords = if (calPerm in grantedPermissions) {
            safeReadAllPages(client, TotalCaloriesBurnedRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()
        val speedRecords = if (speedPerm in grantedPermissions) {
            safeReadAllPages(client, SpeedRecord::class, lookbackWindow.start, lookbackWindow.end, zoneId, queryWarnings)
        } else emptyList()

        // Track actual data origin packages & record counts across all record types
        val packageCounts = linkedMapOf<String, Int>()
        fun countOrigins(records: List<Record>) {
            for (r in records) {
                val pkg = r.metadata.dataOrigin.packageName
                if (pkg.isNotBlank()) {
                    packageCounts[pkg] = (packageCounts[pkg] ?: 0) + 1
                }
            }
        }
        countOrigins(sessions)
        countOrigins(hrRecords)
        countOrigins(stepRecords)
        countOrigins(distRecords)
        countOrigins(calRecords)
        countOrigins(speedRecords)

        val totalScanned = sessions.size + hrRecords.size + stepRecords.size + distRecords.size + calRecords.size + speedRecords.size

        // Map ExerciseSessions + correlate HR, Steps, Distance, Calories, Speed inside each session time range
        val importedSessions = sessions
            .filter { it.metadata.dataOrigin.packageName != context.packageName }
            .sortedByDescending { it.startTime }
            .map { session ->
                val sStartMs = session.startTime.toEpochMilli()
                val sEndMs = session.endTime.toEpochMilli()
                val durationSec = ((sEndMs - sStartMs) / 1000L).coerceAtLeast(1L)
                val originPkg = session.metadata.dataOrigin.packageName
                val sourceName = resolveSourceAppName(context, originPkg)

                val winStartMs = sStartMs - 60_000L
                val winEndMs = sEndMs + 60_000L

                // Heart rate samples inside session window (prefer matching origin if present)
                val matchingHrRecords = hrRecords.filter {
                    it.endTime.toEpochMilli() >= winStartMs && it.startTime.toEpochMilli() <= winEndMs
                }
                val preferredHrRecords = matchingHrRecords.filter { it.metadata.dataOrigin.packageName == originPkg }
                    .ifEmpty { matchingHrRecords }
                val hrSamples = preferredHrRecords.flatMap { rec ->
                    rec.samples
                        .filter { it.time.toEpochMilli() in winStartMs..winEndMs && it.beatsPerMinute in 25..240 }
                        .map { it.beatsPerMinute.toInt() }
                }
                val avgHr = if (hrSamples.isNotEmpty()) hrSamples.average().toInt() else null
                val maxHr = hrSamples.maxOrNull()
                val minHr = hrSamples.minOrNull()

                // Steps overlapping session window
                val matchingSteps = stepRecords.filter {
                    it.endTime.toEpochMilli() >= winStartMs && it.startTime.toEpochMilli() <= winEndMs
                }
                val preferredSteps = matchingSteps.filter { it.metadata.dataOrigin.packageName == originPkg }
                    .ifEmpty { matchingSteps }
                val totalSteps = preferredSteps.sumOf { it.count }.takeIf { it > 0L && preferredSteps.isNotEmpty() }?.toInt()

                // Distance overlapping session window (with AggregateRequest fallback if raw DistanceRecord failed)
                val matchingDist = distRecords.filter {
                    it.endTime.toEpochMilli() >= winStartMs && it.startTime.toEpochMilli() <= winEndMs
                }
                val preferredDist = matchingDist.filter { it.metadata.dataOrigin.packageName == originPkg }
                    .ifEmpty { matchingDist }
                var totalDistMeters = preferredDist.sumOf { it.distance.inMeters }.takeIf { preferredDist.isNotEmpty() && it > 0.0 }
                if (totalDistMeters == null && distPerm in grantedPermissions) {
                    totalDistMeters = try {
                        val sessWindow = HealthConnectSyncEngine.ensureValidTimeWindow(session.startTime, session.endTime)
                        val sessAgg = client.aggregate(
                            AggregateRequest(
                                metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(sessWindow.start, sessWindow.end)
                            )
                        )
                        sessAgg[DistanceRecord.DISTANCE_TOTAL]?.inMeters?.takeIf { it > 0.0 }
                    } catch (_: Exception) {
                        null
                    }
                }

                // Calories overlapping session window
                val matchingCals = calRecords.filter {
                    it.endTime.toEpochMilli() >= winStartMs && it.startTime.toEpochMilli() <= winEndMs
                }
                val preferredCals = matchingCals.filter { it.metadata.dataOrigin.packageName == originPkg }
                    .ifEmpty { matchingCals }
                val totalKcal = preferredCals.sumOf { it.energy.inKilocalories }.takeIf { preferredCals.isNotEmpty() && it > 0.0 }?.toInt()

                // Speed samples overlapping session window
                val matchingSpeed = speedRecords.filter {
                    it.endTime.toEpochMilli() >= winStartMs && it.startTime.toEpochMilli() <= winEndMs
                }
                val preferredSpeed = matchingSpeed.filter { it.metadata.dataOrigin.packageName == originPkg }
                    .ifEmpty { matchingSpeed }
                val speedSamplesKmh = preferredSpeed.flatMap { rec ->
                    rec.samples
                        .filter { it.time.toEpochMilli() in winStartMs..winEndMs && it.speed.inMetersPerSecond >= 0.0 }
                        .map { it.speed.inMetersPerSecond * 3.6 }
                }
                val avgSpeedKmh = if (speedSamplesKmh.isNotEmpty()) {
                    speedSamplesKmh.average().toFloat()
                } else if (totalDistMeters != null && totalDistMeters >= 20.0 && durationSec > 0L) {
                    ((totalDistMeters / 1000.0) / (durationSec / 3600.0)).toFloat()
                } else {
                    null
                }

                val mappedType = HealthConnectSyncEngine.mapExerciseType(session.exerciseType)
                val cleanTitle = session.title?.takeIf { it.isNotBlank() } ?: mappedType.displayName

                ImportedHealthConnectWorkout(
                    externalRecordId = session.metadata.id,
                    title = cleanTitle,
                    activityType = mappedType,
                    startTimeMillis = sStartMs,
                    endTimeMillis = sEndMs,
                    durationSeconds = durationSec,
                    distanceMeters = totalDistMeters,
                    caloriesBurned = totalKcal,
                    averageHeartRate = avgHr,
                    maxHeartRate = maxHr,
                    minHeartRate = minHr,
                    heartRateSampleCount = hrSamples.size,
                    steps = totalSteps,
                    averageSpeedKmh = avgSpeedKmh,
                    sourcePackageName = originPkg,
                    sourceDisplayName = sourceName
                )
            }

        // Latest standalone heart rate sample across Health Connect (e.g., passive watch HR when no session recorded)
        val latestHrSamplePair = hrRecords
            .filter { it.metadata.dataOrigin.packageName != context.packageName }
            .flatMap { rec ->
                val pkg = rec.metadata.dataOrigin.packageName
                rec.samples.map { Triple(it.time.toEpochMilli(), it.beatsPerMinute.toInt(), pkg) }
            }
            .maxByOrNull { it.first }

        // Today's aggregated steps & distance (midnight local time -> now) via Health Connect AggregateRequest
        // to avoid double-counting overlapping sources (e.g., Fastrack Smart + Google Fit + Phone)
        // and survive malformed raw StepsRecord / DistanceRecord entries.
        var todayStepsTotal: Long? = null
        var todayStepsSource: String? = null
        var todayDistanceMeters: Double? = null
        var todayDistanceSource: String? = null

        val todayMetrics = buildSet<AggregateMetric<*>> {
            if (stepsPerm in grantedPermissions) add(StepsRecord.COUNT_TOTAL)
            if (distPerm in grantedPermissions) add(DistanceRecord.DISTANCE_TOTAL)
        }

        if (todayMetrics.isNotEmpty()) {
            val todayWindow = HealthConnectSyncEngine.resolveTodayWindow(now, zoneId)
            HealthConnectSyncEngine.validateQueryWindow(
                queryName = "Aggregate(TodayStepsAndDistance)",
                start = todayWindow.start,
                end = todayWindow.end,
                zoneId = zoneId
            )
            Log.d(
                TAG,
                "Query Aggregate(TodayStepsAndDistance): start=${todayWindow.start}, end=${todayWindow.end}, zone=${zoneId.id}"
            )
            val todayStartMs = todayWindow.start.toEpochMilli()

            try {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = todayMetrics,
                        timeRangeFilter = TimeRangeFilter.between(todayWindow.start, todayWindow.end)
                    )
                )

                val aggOriginPkgs = agg.dataOrigins
                    .map { it.packageName }
                    .filter { it.isNotBlank() && it != context.packageName }
                    .distinct()

                if (stepsPerm in grantedPermissions) {
                    todayStepsTotal = agg[StepsRecord.COUNT_TOTAL] ?: 0L
                    val recordStepOrigins = stepRecords
                        .filter { it.endTime.toEpochMilli() >= todayStartMs && it.metadata.dataOrigin.packageName != context.packageName }
                        .map { it.metadata.dataOrigin.packageName }
                        .filter { it.isNotBlank() }
                        .distinct()
                    todayStepsSource = (aggOriginPkgs + recordStepOrigins)
                        .distinct()
                        .map { resolveSourceAppName(context, it) }
                        .distinct()
                        .joinToString(" · ")
                        .ifBlank { null }
                }

                if (distPerm in grantedPermissions) {
                    todayDistanceMeters = agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
                    val recordDistOrigins = distRecords
                        .filter { it.endTime.toEpochMilli() >= todayStartMs && it.metadata.dataOrigin.packageName != context.packageName }
                        .map { it.metadata.dataOrigin.packageName }
                        .filter { it.isNotBlank() }
                        .distinct()
                    todayDistanceSource = (aggOriginPkgs + recordDistOrigins)
                        .distinct()
                        .map { resolveSourceAppName(context, it) }
                        .distinct()
                        .joinToString(" · ")
                        .ifBlank { null }
                }

                // Register aggregated origins into packageCounts so Detected Fitness Data Sources
                // still reflects contributing apps even if raw readAllPages skipped malformed windows.
                for (pkg in aggOriginPkgs) {
                    if (!packageCounts.containsKey(pkg)) {
                        packageCounts[pkg] = 1
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Aggregate(TodayStepsAndDistance) failed: start=${todayWindow.start}, end=${todayWindow.end}, zone=${zoneId.id}", e)
                queryWarnings.add("Aggregate(TodayStepsAndDistance): ${e.message ?: e.javaClass.simpleName}")
                if (stepsPerm in grantedPermissions && stepRecords.isNotEmpty()) {
                    val todayFiltered = stepRecords.filter {
                        it.endTime.toEpochMilli() >= todayStartMs && it.metadata.dataOrigin.packageName != context.packageName
                    }
                    todayStepsSource = todayFiltered
                        .map { it.metadata.dataOrigin.packageName }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .map { resolveSourceAppName(context, it) }
                        .distinct()
                        .joinToString(" · ")
                        .ifBlank { null }
                    todayStepsTotal = todayFiltered
                        .groupBy { it.metadata.dataOrigin.packageName }
                        .maxOfOrNull { (_, list) -> list.sumOf { it.count } } ?: 0L
                }
            }
        }

        // Latest 24h steps summary (only from non-empty StepsRecords)
        val dayAgoMs = end.minus(1, ChronoUnit.DAYS).toEpochMilli()
        val last24hSteps = stepRecords.filter {
            it.endTime.toEpochMilli() >= dayAgoMs && it.metadata.dataOrigin.packageName != context.packageName
        }
        val recentStepsSum = if (last24hSteps.isNotEmpty()) {
            // Group by origin package and take primary watch/companion source total to avoid double counting multiple apps
            last24hSteps.groupBy { it.metadata.dataOrigin.packageName }
                .maxByOrNull { (_, list) -> list.sumOf { it.count } }
        } else null

        // Build unified detected sources list (recorded origins + installed companion apps)
        val sourceList = mutableListOf<HealthConnectDataSourceInfo>()
        for ((pkg, count) in packageCounts) {
            if (pkg == context.packageName) continue
            sourceList.add(
                HealthConnectDataSourceInfo(
                    packageName = pkg,
                    displayName = resolveSourceAppName(context, pkg),
                    recordCount = count,
                    hasImportedRecords = count > 0,
                    isInstalledOnDevice = isPackageInstalled(context, pkg)
                )
            )
        }
        for (pkg in knownCompanionPackages) {
            if (sourceList.none { it.packageName == pkg } && isPackageInstalled(context, pkg)) {
                sourceList.add(
                    HealthConnectDataSourceInfo(
                        packageName = pkg,
                        displayName = resolveSourceAppName(context, pkg),
                        recordCount = 0,
                        hasImportedRecords = false,
                        isInstalledOnDevice = true
                    )
                )
            }
        }

        // Weekly Sunday -> Saturday aggregated steps using StepsRecord.COUNT_TOTAL
        val weekWindows = HealthConnectSyncEngine.resolveSundayToSaturdayWeekWindows(now, zoneId)
        val weeklySteps = if (stepsPerm in grantedPermissions) {
            weekWindows.map { day ->
                when {
                    day.isFuture -> DailyStepSummary(
                        dayInitial = day.dayInitial,
                        dayName = day.dayName,
                        dateIso = day.dateIso,
                        steps = null,
                        isToday = false,
                        isFuture = true
                    )
                    day.isToday -> DailyStepSummary(
                        dayInitial = day.dayInitial,
                        dayName = day.dayName,
                        dateIso = day.dateIso,
                        steps = todayStepsTotal ?: 0L,
                        isToday = true,
                        isFuture = false
                    )
                    else -> {
                        val win = day.window
                        val daySteps = if (win != null) {
                            try {
                                val dayAgg = client.aggregate(
                                    AggregateRequest(
                                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                                        timeRangeFilter = TimeRangeFilter.between(win.start, win.end)
                                    )
                                )
                                dayAgg[StepsRecord.COUNT_TOTAL] ?: 0L
                            } catch (e: Exception) {
                                Log.w(TAG, "Weekly aggregate failed for ${day.dateIso}: ${e.message}")
                                null
                            }
                        } else null
                        DailyStepSummary(
                            dayInitial = day.dayInitial,
                            dayName = day.dayName,
                            dateIso = day.dateIso,
                            steps = daySteps,
                            isToday = false,
                            isFuture = false
                        )
                    }
                }
            }
        } else {
            emptyList()
        }

        HealthConnectReadPayload(
            importedWorkouts = importedSessions,
            detectedSources = sourceList.sortedByDescending { it.recordCount },
            totalRecordsScanned = totalScanned,
            latestHeartRateBpm = latestHrSamplePair?.second,
            latestHeartRateSource = latestHrSamplePair?.third?.let { resolveSourceAppName(context, it) },
            latestHeartRateTimeMillis = latestHrSamplePair?.first,
            todayStepsTotal = todayStepsTotal,
            todayStepsSource = todayStepsSource,
            todayDistanceMeters = todayDistanceMeters,
            todayDistanceSource = todayDistanceSource,
            recentStepsTotal = recentStepsSum?.value?.sumOf { it.count },
            recentStepsSource = recentStepsSum?.key?.let { resolveSourceAppName(context, it) },
            weeklySteps = weeklySteps,
            queryWarnings = queryWarnings
        )
    }

    private suspend fun <T : Record> safeReadAllPages(
        client: HealthConnectClient,
        recordType: KClass<T>,
        start: Instant,
        end: Instant,
        zoneId: ZoneId,
        warnings: MutableList<String>
    ): List<T> {
        val typeName = recordType.simpleName ?: "Record"
        HealthConnectSyncEngine.validateQueryWindow("readRecords($typeName)", start, end, zoneId)
        Log.d(TAG, "Query readRecords($typeName): start=$start, end=$end, zone=${zoneId.id}")
        return try {
            val isolated = HealthConnectSyncEngine.readWithWindowIsolation(
                start = start,
                end = end,
                minWindowMillis = 60 * 60 * 1000L, // isolate down to 1-hour buckets
                maxReadAttempts = 40
            ) { winStart, winEnd ->
                readAllPages(client, recordType, TimeRangeFilter.between(winStart, winEnd))
            }

            // Deduplicate records that overlap split window boundaries by metadata.id
            val deduped = isolated.records.distinctBy { it.metadata.id }
            if (isolated.skippedWindowsCount > 0) {
                val msg = "$typeName: preserved ${deduped.size} valid record(s); skipped ${isolated.skippedWindowsCount} malformed time window(s) (${isolated.firstErrorMessage})."
                Log.w(TAG, msg)
                warnings.add(msg)
            }
            deduped
        } catch (sec: SecurityException) {
            throw sec
        } catch (e: Exception) {
            Log.e(TAG, "Query readRecords($typeName) failed: start=$start, end=$end, zone=${zoneId.id}", e)
            warnings.add("$typeName: ${e.message ?: e.javaClass.simpleName}")
            emptyList()
        }
    }

    private suspend fun <T : Record> readAllPages(
        client: HealthConnectClient,
        recordType: KClass<T>,
        range: TimeRangeFilter
    ): List<T> {
        val collected = mutableListOf<T>()
        var pageToken: String? = null
        var safetyPages = 0
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = recordType,
                    timeRangeFilter = range,
                    pageSize = 200,
                    pageToken = pageToken
                )
            )
            collected.addAll(response.records)
            pageToken = response.pageToken
            safetyPages++
        } while (!pageToken.isNullOrBlank() && safetyPages < 50)
        return collected
    }

    fun resolveSourceAppName(context: Context, packageName: String): String {
        if (packageName.isBlank()) return "Unknown Source"
        // Prefer real Android app label when package visibility allows
        try {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            val label = context.packageManager.getApplicationLabel(appInfo)?.toString()?.trim()
            if (!label.isNullOrBlank()) return label
        } catch (_: Exception) { }
        return HealthConnectSyncEngine.fallbackSourceDisplayName(packageName)
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Creates an Intent to open the Health Connect settings / permission management screen or Play Store install page.
     */
    fun createSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS")
            intent.putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
            if (context.packageManager.resolveActivity(intent, 0) != null) {
                return intent
            }
        }

        val standaloneIntent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
        if (context.packageManager.resolveActivity(standaloneIntent, 0) != null) {
            return standaloneIntent
        }

        val providerSpecific = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
        )
        if (context.packageManager.resolveActivity(providerSpecific, 0) != null) {
            return providerSpecific
        }

        return Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE")
        )
    }
}
