package com.kinetra.app.ui.tracking

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.community.repository.CommunityRepository
import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.hydration.HydrationPreferencesManager
import com.kinetra.app.tracking.hydration.HydrationReminderMode
import com.kinetra.app.tracking.model.*
import com.kinetra.app.tracking.repository.LiveActivitySyncManager
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.tracking.route.OpenRouteServiceProvider
import com.kinetra.app.tracking.route.PlannedRoute
import com.kinetra.app.tracking.route.RouteFollowProgress
import com.kinetra.app.tracking.route.RoutePlannerManager
import com.kinetra.app.tracking.route.RouteWaypoint
import com.kinetra.app.tracking.service.TrackingForegroundService
import com.kinetra.app.wearable.WearableBrand
import com.kinetra.app.wearable.WearableManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * ViewModel for real-time phone-first and optional wearable sports tracking.
 */
class LiveTrackingViewModel : ViewModel() {

    private val _selectedActivity = MutableStateFlow(ActivityType.RUNNING)
    val selectedActivity: StateFlow<ActivityType> = _selectedActivity.asStateFlow()

    val trackingState = TrackingForegroundService.trackingState
    val liveMetrics = TrackingForegroundService.liveMetrics
    val routePoints = TrackingForegroundService.routePoints
    val routeFollowProgress: StateFlow<RouteFollowProgress> = TrackingForegroundService.routeFollowProgress
    val isAudioCoachingEnabled = TrackingForegroundService.isAudioCoachingEnabled

    val hydrationPreferences = HydrationPreferencesManager.preferences
    val hydrationProgress = TrackingForegroundService.hydrationProgress
    val activeHydrationPrompt = TrackingForegroundService.activeHydrationPrompt
    val hydrationNotificationBlocked = TrackingForegroundService.hydrationNotificationBlocked

    val savedRoutes: StateFlow<List<PlannedRoute>> = RoutePlannerManager.savedRoutes
    val selectedRoute: StateFlow<PlannedRoute?> = RoutePlannerManager.selectedRoute

    val activeDevice = WearableManager.activeDevice
    val isUsingPhoneFallback = WearableManager.isUsingPhoneFallback
    val liveMotion = WearableManager.currentMotion
    val wearableDisconnectNotice = WearableManager.wearableDisconnectNotice

    private val routeProvider = OpenRouteServiceProvider()
    private val _routeRecalcStatus = MutableStateFlow<String?>(null)
    val routeRecalcStatus: StateFlow<String?> = _routeRecalcStatus.asStateFlow()
    private val _isRecalculatingRoute = MutableStateFlow(false)
    val isRecalculatingRoute: StateFlow<Boolean> = _isRecalculatingRoute.asStateFlow()

    private var workoutStartTime: Long = 0L

    fun setActivity(type: ActivityType) {
        if (trackingState.value == TrackingState.IDLE) {
            _selectedActivity.value = type
        }
    }

    fun selectPlannedRoute(route: PlannedRoute?) {
        RoutePlannerManager.selectRoute(route)
    }

    fun createCustomLoopRoute(name: String, distanceKm: Double) {
        val anchor = routePoints.value.lastOrNull()
        RoutePlannerManager.createAndSelectLoopRoute(
            name = name,
            activityType = _selectedActivity.value,
            distanceKm = distanceKm,
            anchorLocation = anchor
        )
    }

    fun dismissWearableNotice() {
        WearableManager.dismissWearableNotice()
    }

    fun dismissRouteRecalcStatus() {
        _routeRecalcStatus.value = null
    }

    fun recalculateActiveRoute() {
        val active = selectedRoute.value ?: return
        val currentGps = routePoints.value.lastOrNull() ?: run {
            _routeRecalcStatus.value = "Waiting for GPS fix to recalculate."
            return
        }
        val destPoint = active.destinationPoint ?: active.waypoints.lastOrNull()?.let {
            RouteWaypoint("Destination", it.latitude, it.longitude)
        } ?: return

        if (_isRecalculatingRoute.value) return
        _isRecalculatingRoute.value = true
        _routeRecalcStatus.value = "Recalculating route…"

        viewModelScope.launch {
            val result = routeProvider.calculatePointToPointRoutes(
                activityType = active.activityType,
                start = RouteWaypoint("Current Location", currentGps.latitude, currentGps.longitude),
                destination = destPoint
            )
            _isRecalculatingRoute.value = false
            result.onSuccess { alternatives ->
                val newRoute = alternatives.firstOrNull()
                if (newRoute != null) {
                    RoutePlannerManager.selectRoute(
                        newRoute.copy(name = "${active.name} (Rerouted)")
                    )
                    _routeRecalcStatus.value = "Route updated (${newRoute.formattedDistanceKm})."
                } else {
                    _routeRecalcStatus.value = "No alternative path returned."
                }
            }.onFailure { err ->
                _routeRecalcStatus.value = err.message ?: "Unable to recalculate route right now."
            }
        }
    }

    fun startTracking(context: Context) {
        if (trackingState.value == TrackingState.TRACKING) return
        workoutStartTime = System.currentTimeMillis()
        TrackingForegroundService.start(context, _selectedActivity.value)
    }

    fun pauseTracking(context: Context) {
        if (trackingState.value != TrackingState.TRACKING) return
        TrackingForegroundService.pause(context)
    }

    fun resumeTracking(context: Context) {
        if (trackingState.value != TrackingState.PAUSED) return
        TrackingForegroundService.resume(context)
    }

    fun toggleAudioCoaching(context: Context) {
        val current = isAudioCoachingEnabled.value
        TrackingForegroundService.setAudioCoachingEnabled(context, !current)
    }

    fun setHydrationEnabled(enabled: Boolean) {
        HydrationPreferencesManager.setEnabled(_selectedActivity.value, enabled)
    }

    fun setHydrationMode(mode: HydrationReminderMode) {
        HydrationPreferencesManager.setMode(_selectedActivity.value, mode)
    }

    fun setHydrationTimeMinutes(minutes: Int) {
        HydrationPreferencesManager.setTimeIntervalMinutes(_selectedActivity.value, minutes)
    }

    fun setHydrationDistanceKm(km: Double) {
        HydrationPreferencesManager.setDistanceIntervalKm(_selectedActivity.value, km)
    }

    fun acknowledgeHydration(context: Context) {
        TrackingForegroundService.acknowledgeHydration(context)
    }

    fun snoozeHydration(context: Context) {
        TrackingForegroundService.snoozeHydration(context)
    }

    fun saveManualIndoorOrSwimWorkout(
        activityType: ActivityType,
        distanceKm: Double,
        durationMinutes: Int
    ): WorkoutSession? {
        if (distanceKm <= 0.0 || durationMinutes <= 0) return null
        val durationSec = durationMinutes * 60L
        val distanceMeters = distanceKm * 1000.0
        val now = System.currentTimeMillis()
        val paceSec = TrackingEngine.calculatePaceSecondsPerKm(distanceMeters, durationSec)
        val paceFormatted = if (paceSec > 0f && paceSec <= 3600f) {
            String.format(Locale.US, "%d'%02d\"", (paceSec / 60).toInt(), (paceSec % 60).toInt())
        } else {
            "--'--\""
        }
        val avgSpeed = TrackingEngine.calculateAverageSpeedKmh(distanceMeters, durationSec)
        val calories = TrackingEngine.calculateCalories(activityType, durationSec)

        val session = WorkoutSession(
            id = "wk_${UUID.randomUUID().toString().take(8)}",
            activityType = activityType,
            startTimeMillis = now - (durationSec * 1000L),
            endTimeMillis = now,
            durationSeconds = durationSec,
            distanceMeters = distanceMeters,
            averageSpeedKmh = avgSpeed,
            averagePaceFormatted = paceFormatted,
            caloriesBurned = calories,
            routeCoordinates = emptyList(),
            wearableBrand = WearableBrand.PHONE_FALLBACK,
            isSyncedToBackend = false,
            sourceType = "manual"
        )
        WorkoutRepository.saveWorkout(session)
        return session
    }

    fun stopTracking(context: Context): WorkoutSession? {
        if (trackingState.value == TrackingState.IDLE) return null
        val currentMetrics = liveMetrics.value
        val currentRoute = routePoints.value
        val serviceSessionId = TrackingForegroundService.activeClientSessionId.value
            ?: "wk_${UUID.randomUUID().toString().take(8)}"
        val startedAt = TrackingForegroundService.workoutStartTimeMillis.value
            .takeIf { it > 0L } ?: workoutStartTime
        val (finalSeq, unsentPoints) = TrackingForegroundService.nextSequenceAndUnsentPoints()
        val endTime = System.currentTimeMillis()
        val duration = currentMetrics.durationSeconds
        val planned = RoutePlannerManager.selectedRoute.value

        TrackingForegroundService.stop(context)

        if (duration < 3) return null

        val avgSpeed = if (currentMetrics.averageSpeedKmh > 0f) {
            currentMetrics.averageSpeedKmh
        } else {
            TrackingEngine.calculateAverageSpeedKmh(currentMetrics.distanceMeters, duration)
        }

        val session = WorkoutSession(
            id = serviceSessionId,
            activityType = _selectedActivity.value,
            startTimeMillis = startedAt,
            endTimeMillis = endTime,
            durationSeconds = duration,
            distanceMeters = currentMetrics.distanceMeters,
            averageSpeedKmh = avgSpeed,
            averagePaceFormatted = currentMetrics.formattedPace,
            caloriesBurned = currentMetrics.calories,
            averageHeartRate = currentMetrics.heartRate,
            maxHeartRate = null, // Never invent synthetic max HR
            routeCoordinates = currentRoute,
            wearableBrand = activeDevice.value?.brand ?: if (isUsingPhoneFallback.value) WearableBrand.PHONE_FALLBACK else WearableBrand.GENERIC_BLE,
            isSyncedToBackend = false,
            steps = currentMetrics.steps,
            elevationGainMeters = currentMetrics.elevationGainMeters,
            sourceType = if (_selectedActivity.value.usesPhoneGps) {
                if (isUsingPhoneFallback.value) "gps_estimate" else "wearable_import"
            } else {
                "manual"
            },
            plannedRouteName = planned?.name
        )

        WorkoutRepository.saveWorkout(session)
        if (session.sourceType != "manual") {
            viewModelScope.launch {
                val syncedLive = runCatching {
                    LiveActivitySyncManager.finalizeSession(session, finalSeq, unsentPoints)
                }.getOrDefault(false)
                if (!syncedLive) {
                    runCatching { CommunityRepository.syncWorkoutSession(session) }
                }
            }
        }
        return session
    }

    fun discardTracking(context: Context) {
        TrackingForegroundService.discard(context)
    }

    fun resetTracking() {
        TrackingForegroundService.resetToIdle()
    }
}
