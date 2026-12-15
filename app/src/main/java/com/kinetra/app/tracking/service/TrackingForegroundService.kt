package com.kinetra.app.tracking.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.kinetra.app.MainActivity
import com.kinetra.app.R
import com.kinetra.app.tracking.audio.AnnouncementType
import com.kinetra.app.tracking.audio.AudioCoachEngine
import com.kinetra.app.tracking.audio.AudioCoachingManager
import com.kinetra.app.tracking.audio.AudioCoachingMessageBuilder
import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.hydration.HydrationPreferencesManager
import com.kinetra.app.tracking.hydration.HydrationProgressStatus
import com.kinetra.app.tracking.hydration.HydrationReminderEngine
import com.kinetra.app.tracking.hydration.HydrationTriggerEvent
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsAccuracyLevel
import com.kinetra.app.tracking.model.GpsConnectionStatus
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.LiveMetrics
import com.kinetra.app.tracking.model.TrackingState
import com.kinetra.app.tracking.repository.ActiveTrackingSnapshot
import com.kinetra.app.tracking.repository.LiveActivitySyncManager
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.tracking.route.RouteFollowProgress
import com.kinetra.app.tracking.route.RouteNavigationTracker
import com.kinetra.app.tracking.route.RoutePlannerManager
import com.kinetra.app.tracking.route.RouteProgressCalculator
import com.kinetra.app.tracking.sensor.PhoneStepTracker
import com.kinetra.app.ui.notifications.NotificationHelper
import com.kinetra.app.wearable.WearableManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Android 14-compliant Foreground Service for uninterrupted phone-based and optional wearable workout tracking.
 *
 * Uses Android's LocationManager (GPS + Network providers) and hardware Step Counter as primary
 * tracking sources, remaining fully operational without any connected Bluetooth wearable.
 */
class TrackingForegroundService : Service(), LocationListener {

    companion object {
        private const val GPS_TAG = "KinetraGps"
        const val CHANNEL_ID = "kinetra_live_tracking_channel"
        const val NOTIFICATION_ID = 2024

        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_DISCARD = "ACTION_DISCARD"
        const val ACTION_SET_AUDIO_COACHING = "ACTION_SET_AUDIO_COACHING"
        const val ACTION_HYDRATION_GOT_IT = "ACTION_HYDRATION_GOT_IT"
        const val ACTION_HYDRATION_SNOOZE = "ACTION_HYDRATION_SNOOZE"
        const val ACTION_RECOVER = "ACTION_RECOVER"
        const val EXTRA_ACTIVITY_TYPE = "EXTRA_ACTIVITY_TYPE"
        const val EXTRA_AUDIO_COACHING_ENABLED = "EXTRA_AUDIO_COACHING_ENABLED"
        private const val LIVE_SYNC_INTERVAL_MS = 12_000L

        private val _trackingState = MutableStateFlow(TrackingState.IDLE)
        val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

        private val _activeClientSessionId = MutableStateFlow<String?>(null)
        val activeClientSessionId: StateFlow<String?> = _activeClientSessionId.asStateFlow()

        private val _workoutStartTimeMillis = MutableStateFlow(0L)
        val workoutStartTimeMillis: StateFlow<Long> = _workoutStartTimeMillis.asStateFlow()

        @Volatile
        private var currentSequenceNumber = 0

        @Volatile
        private var lastSyncedPointIndex = 0

        fun nextSequenceAndUnsentPoints(): Pair<Int, List<GpsPoint>> {
            currentSequenceNumber += 1
            val allPts = _routePoints.value
            val startIdx = lastSyncedPointIndex.coerceIn(0, allPts.size)
            val unsent = if (startIdx < allPts.size) allPts.subList(startIdx, allPts.size).toList() else emptyList()
            lastSyncedPointIndex = allPts.size
            return currentSequenceNumber to unsent
        }

        private val _liveMetrics = MutableStateFlow(LiveMetrics())
        val liveMetrics: StateFlow<LiveMetrics> = _liveMetrics.asStateFlow()

        private val _routePoints = MutableStateFlow<List<GpsPoint>>(emptyList())
        val routePoints: StateFlow<List<GpsPoint>> = _routePoints.asStateFlow()

        private val _routeFollowProgress = MutableStateFlow(RouteFollowProgress())
        val routeFollowProgress: StateFlow<RouteFollowProgress> = _routeFollowProgress.asStateFlow()

        private val _isAudioCoachingEnabled = MutableStateFlow(false)
        val isAudioCoachingEnabled: StateFlow<Boolean> = _isAudioCoachingEnabled.asStateFlow()

        private val _hydrationProgress = MutableStateFlow(HydrationProgressStatus())
        val hydrationProgress: StateFlow<HydrationProgressStatus> = _hydrationProgress.asStateFlow()

        private val _activeHydrationPrompt = MutableStateFlow<HydrationTriggerEvent?>(null)
        val activeHydrationPrompt: StateFlow<HydrationTriggerEvent?> = _activeHydrationPrompt.asStateFlow()

        private val _hydrationNotificationBlocked = MutableStateFlow(false)
        val hydrationNotificationBlocked: StateFlow<Boolean> = _hydrationNotificationBlocked.asStateFlow()

        fun acknowledgeHydration(context: Context) {
            _activeHydrationPrompt.value = null
            NotificationHelper.cancelHydrationNotification(context)
            try {
                context.startService(
                    Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_HYDRATION_GOT_IT }
                )
            } catch (_: Exception) {}
        }

        fun snoozeHydration(context: Context) {
            _activeHydrationPrompt.value = null
            NotificationHelper.cancelHydrationNotification(context)
            try {
                context.startService(
                    Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_HYDRATION_SNOOZE }
                )
            } catch (_: Exception) {}
        }

        fun recoverIfNeeded(context: Context) {
            if (_trackingState.value != TrackingState.IDLE) return
            val snapshot = WorkoutRepository.getActiveSnapshot() ?: return
            if (snapshot.trackingState != TrackingState.TRACKING && snapshot.trackingState != TrackingState.PAUSED) {
                return
            }
            val intent = Intent(context, TrackingForegroundService::class.java).apply {
                action = ACTION_RECOVER
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {}
        }

        fun setAudioCoachingEnabled(context: Context, enabled: Boolean) {
            _isAudioCoachingEnabled.value = enabled
            val intent = Intent(context, TrackingForegroundService::class.java).apply {
                action = ACTION_SET_AUDIO_COACHING
                putExtra(EXTRA_AUDIO_COACHING_ENABLED, enabled)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }

        fun start(context: Context, activityType: ActivityType) {
            val intent = Intent(context, TrackingForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ACTIVITY_TYPE, activityType.name)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) { }
        }

        fun pause(context: Context) {
            try {
                context.startService(Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_PAUSE })
            } catch (_: Exception) {}
        }

        fun resume(context: Context) {
            try {
                context.startService(Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_RESUME })
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            try {
                context.startService(Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_STOP })
            } catch (_: Exception) {}
        }

        fun discard(context: Context) {
            try {
                context.startService(Intent(context, TrackingForegroundService::class.java).apply { action = ACTION_DISCARD })
            } catch (_: Exception) {}
        }

        fun resetToIdle() {
            _trackingState.value = TrackingState.IDLE
            _activeClientSessionId.value = null
            _workoutStartTimeMillis.value = 0L
            currentSequenceNumber = 0
            lastSyncedPointIndex = 0
            _liveMetrics.value = LiveMetrics()
            _routePoints.value = emptyList()
            _routeFollowProgress.value = RouteFollowProgress()
            _isAudioCoachingEnabled.value = false
            _hydrationProgress.value = HydrationProgressStatus()
            _activeHydrationPrompt.value = null
            _hydrationNotificationBlocked.value = false
        }
    }

    private var locationManager: LocationManager? = null
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var fusedLocationCallback: LocationCallback? = null
    private var stepTracker: PhoneStepTracker? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var activityType = ActivityType.RUNNING
    private var timerJob: Job? = null
    private var liveSyncJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    private var durationSeconds = 0L
    private var activeElapsedBaseMillis = 0L
    private var activeSegmentStartElapsedMillis = 0L
    private var distanceMeters = 0.0
    private var elevationGainMeters = 0.0
    private var lastValidPoint: GpsPoint? = null
    private var lastReliableAltitude: Double? = null
    private var lastFixTimestampMillis = 0L
    private var lastGpsProviderFixMillis = 0L
    private var searchingStartedElapsedMillis = 0L
    private var lastReportedAccuracyMeters: Float? = null
    private var lastSpeedMps = 0f

    // Hydration Reminder Engine
    private val hydrationEngine = HydrationReminderEngine()

    // Audio-Assisted Fitness Coaching State
    private var audioCoachEngine: AudioCoachEngine? = null
    private var announcedStartSessionId: String? = null
    private var lastAnnouncedDistanceStep = 0
    private var lastAnnouncedTimeStep = 0
    private var milestoneCount = 0

    // Route Navigation State
    private val routeNavigationTracker = RouteNavigationTracker()
    private var lastNavEvaluatedFixTimeMillis = 0L
    private var lastNavCueTimeMillis = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        fusedLocationClient = runCatching { LocationServices.getFusedLocationProviderClient(this) }.getOrNull()
        stepTracker = PhoneStepTracker(applicationContext)
        audioCoachEngine = AudioCoachEngine(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val typeName = intent.getStringExtra(EXTRA_ACTIVITY_TYPE) ?: ActivityType.RUNNING.name
                activityType = try { ActivityType.valueOf(typeName) } catch (_: Exception) { ActivityType.RUNNING }
                startTracking()
            }
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
            ACTION_DISCARD -> discardTracking()
            ACTION_SET_AUDIO_COACHING -> {
                val enabled = intent.getBooleanExtra(EXTRA_AUDIO_COACHING_ENABLED, false)
                handleAudioCoachingToggle(enabled)
            }
            ACTION_HYDRATION_GOT_IT -> {
                hydrationEngine.acknowledge()
                _activeHydrationPrompt.value = null
                NotificationHelper.cancelHydrationNotification(this)
                updateHydrationProgress()
                persistActiveSessionSnapshot()
            }
            ACTION_HYDRATION_SNOOZE -> {
                hydrationEngine.snooze(currentActiveSeconds())
                _activeHydrationPrompt.value = null
                NotificationHelper.cancelHydrationNotification(this)
                updateHydrationProgress()
                persistActiveSessionSnapshot()
            }
            ACTION_RECOVER -> recoverFromSnapshot()
        }
        return START_STICKY
    }

    private fun currentActiveSeconds(): Long {
        val segmentMs = if (_trackingState.value == TrackingState.TRACKING && activeSegmentStartElapsedMillis > 0L) {
            (SystemClock.elapsedRealtime() - activeSegmentStartElapsedMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        return ((activeElapsedBaseMillis + segmentMs) / 1000L).coerceAtLeast(0L)
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kinetra:LiveTrackingWakeLock")
                wakeLock?.setReferenceCounted(false)
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(4 * 60 * 60 * 1000L) // Max 4h safety ceiling
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
    }

    private fun startTracking() {
        if (_trackingState.value == TrackingState.TRACKING || _trackingState.value == TrackingState.PAUSED) {
            return
        }
        durationSeconds = 0L
        activeElapsedBaseMillis = 0L
        activeSegmentStartElapsedMillis = SystemClock.elapsedRealtime()
        distanceMeters = 0.0
        elevationGainMeters = 0.0
        lastValidPoint = null
        lastReliableAltitude = null
        lastFixTimestampMillis = 0L
        lastGpsProviderFixMillis = 0L
        searchingStartedElapsedMillis = SystemClock.elapsedRealtime()
        lastReportedAccuracyMeters = null
        lastSpeedMps = 0f
        lastAnnouncedDistanceStep = 0
        lastAnnouncedTimeStep = 0
        milestoneCount = 0
        currentSequenceNumber = 0
        lastSyncedPointIndex = 0

        val hydrationPref = HydrationPreferencesManager.getPreference(activityType)
        hydrationEngine.startSession(hydrationPref)
        _activeHydrationPrompt.value = null
        _hydrationNotificationBlocked.value = hydrationPref.enabled && !NotificationHelper.hasNotificationPermission(this)
        NotificationHelper.cancelHydrationNotification(this)

        val sessionId = "wk_${UUID.randomUUID().toString().take(8)}"
        _activeClientSessionId.value = sessionId
        _workoutStartTimeMillis.value = System.currentTimeMillis()
        _routePoints.value = emptyList()
        val activePlannedRoute = RoutePlannerManager.selectedRoute.value
        routeNavigationTracker.reset(activePlannedRoute)
        lastNavEvaluatedFixTimeMillis = 0L
        lastNavCueTimeMillis = 0L
        _routeFollowProgress.value = RouteProgressCalculator.evaluateRouteProgress(null, activePlannedRoute)
        _trackingState.value = TrackingState.TRACKING

        val defaultAudioEnabled = AudioCoachingManager.settings.value.enabled
        _isAudioCoachingEnabled.value = defaultAudioEnabled

        acquireWakeLock()
        startForegroundWithNotification()
        if (activityType.usesPhoneGps) {
            startLocationUpdates()
        }
        stepTracker?.startSession()
        val activeWearable = WearableManager.activeDevice.value
        val isWatchDevice = activeWearable != null && activeWearable.brand != com.kinetra.app.wearable.WearableBrand.PHONE_FALLBACK
        WearableManager.sourceCoordinator.reset(
            deviceName = if (isWatchDevice) activeWearable?.name else null,
            initialConnectionState = if (isWatchDevice) WearableManager.connectionState.value else com.kinetra.app.wearable.WearableConnectionState.DISCONNECTED
        )
        WearableManager.sourceCoordinator.setPhoneStepSensorAvailable(stepTracker?.getCurrentSessionStepsOrNull() != null)
        recalculateMetrics()
        persistActiveSessionSnapshot()
        startTimer()
        startLiveSyncLoop()
        sendLiveActionBatch("start")

        if (defaultAudioEnabled && announcedStartSessionId != sessionId) {
            announcedStartSessionId = sessionId
            val startMsg = AudioCoachingMessageBuilder.buildStartMessage(activityType)
            audioCoachEngine?.speak(startMsg, flushQueue = true)
        }
    }

    private fun pauseTracking() {
        if (_trackingState.value != TrackingState.TRACKING) return
        if (activeSegmentStartElapsedMillis > 0L) {
            activeElapsedBaseMillis += (SystemClock.elapsedRealtime() - activeSegmentStartElapsedMillis).coerceAtLeast(0L)
            activeSegmentStartElapsedMillis = 0L
            durationSeconds = (activeElapsedBaseMillis / 1000L).coerceAtLeast(0L)
        }
        _trackingState.value = TrackingState.PAUSED
        timerJob?.cancel()
        timerJob = null
        liveSyncJob?.cancel()
        liveSyncJob = null
        stepTracker?.setPaused(true)
        lastSpeedMps = 0f
        recalculateMetrics()
        persistActiveSessionSnapshot()
        updateNotification()
        sendLiveActionBatch("pause")

        if (_isAudioCoachingEnabled.value) {
            val pauseMsg = AudioCoachingMessageBuilder.buildPauseMessage()
            audioCoachEngine?.speak(pauseMsg, flushQueue = true)
        }
    }

    private fun resumeTracking() {
        if (_trackingState.value != TrackingState.PAUSED) return
        activeSegmentStartElapsedMillis = SystemClock.elapsedRealtime()
        _trackingState.value = TrackingState.TRACKING
        // Clear lastValidPoint so movement during pause does not create a straight-line distance jump
        lastValidPoint = null
        searchingStartedElapsedMillis = SystemClock.elapsedRealtime()
        acquireWakeLock()
        stepTracker?.setPaused(false)
        recalculateMetrics()
        persistActiveSessionSnapshot()
        startTimer()
        startLiveSyncLoop()
        updateNotification()
        sendLiveActionBatch("resume")

        if (_isAudioCoachingEnabled.value) {
            val resumeMsg = AudioCoachingMessageBuilder.buildResumeMessage()
            audioCoachEngine?.speak(resumeMsg, flushQueue = true)
        }
    }

    private fun stopTracking() {
        if (activeSegmentStartElapsedMillis > 0L) {
            activeElapsedBaseMillis += (SystemClock.elapsedRealtime() - activeSegmentStartElapsedMillis).coerceAtLeast(0L)
            activeSegmentStartElapsedMillis = 0L
            durationSeconds = (activeElapsedBaseMillis / 1000L).coerceAtLeast(0L)
        }
        _trackingState.value = TrackingState.FINISHED
        timerJob?.cancel()
        timerJob = null
        liveSyncJob?.cancel()
        liveSyncJob = null
        stopLocationUpdates()
        stepTracker?.stopSession()
        releaseWakeLock()
        hydrationEngine.stopOrDiscard()
        _activeHydrationPrompt.value = null
        _hydrationProgress.value = HydrationProgressStatus()
        NotificationHelper.cancelHydrationNotification(this)
        WorkoutRepository.clearActiveSnapshot()

        if (_isAudioCoachingEnabled.value) {
            val finishMsg = AudioCoachingMessageBuilder.buildFinishMessage(activityType, _liveMetrics.value)
            audioCoachEngine?.speak(finishMsg, flushQueue = true)
        }

        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        stopSelf()
    }

    private fun discardTracking() {
        val discardedId = _activeClientSessionId.value
        val startedAt = _workoutStartTimeMillis.value
        val snapshotMetrics = _liveMetrics.value
        activeElapsedBaseMillis = 0L
        activeSegmentStartElapsedMillis = 0L
        timerJob?.cancel()
        timerJob = null
        liveSyncJob?.cancel()
        liveSyncJob = null
        stopLocationUpdates()
        stepTracker?.stopSession()
        releaseWakeLock()
        hydrationEngine.stopOrDiscard()
        _activeHydrationPrompt.value = null
        _hydrationProgress.value = HydrationProgressStatus()
        NotificationHelper.cancelHydrationNotification(this)
        WorkoutRepository.clearActiveSnapshot()

        if (!discardedId.isNullOrBlank()) {
            val (seq, _) = nextSequenceAndUnsentPoints()
            val req = LiveActivitySyncManager.buildLiveBatchRequest(
                clientSessionId = discardedId,
                action = "discard",
                sequenceNumber = seq,
                activityType = activityType,
                startTimeMillis = startedAt,
                metrics = snapshotMetrics,
                unsentPoints = emptyList()
            )
            scope.launch {
                LiveActivitySyncManager.sendOrQueueBatch(req)
            }
        }

        resetToIdle()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        stopSelf()
    }

    private fun startLiveSyncLoop() {
        liveSyncJob?.cancel()
        liveSyncJob = scope.launch {
            while (isActive && _trackingState.value == TrackingState.TRACKING) {
                delay(LIVE_SYNC_INTERVAL_MS)
                if (_trackingState.value == TrackingState.TRACKING) {
                    sendLiveActionBatch("batch")
                }
            }
        }
    }

    private fun sendLiveActionBatch(action: String) {
        val sessionId = _activeClientSessionId.value ?: return
        if (!activityType.usesPhoneGps && action == "batch") return
        val (seq, unsent) = nextSequenceAndUnsentPoints()
        val req = LiveActivitySyncManager.buildLiveBatchRequest(
            clientSessionId = sessionId,
            action = action,
            sequenceNumber = seq,
            activityType = activityType,
            startTimeMillis = _workoutStartTimeMillis.value,
            metrics = _liveMetrics.value,
            unsentPoints = unsent
        )
        scope.launch {
            LiveActivitySyncManager.sendOrQueueBatch(req)
        }
    }

    private fun persistActiveSessionSnapshot() {
        val sessionId = _activeClientSessionId.value ?: return
        val state = _trackingState.value
        if (state != TrackingState.TRACKING && state != TrackingState.PAUSED) return
        WorkoutRepository.saveActiveSnapshot(
            ActiveTrackingSnapshot(
                clientSessionId = sessionId,
                activityType = activityType,
                trackingState = state,
                startTimeMillis = _workoutStartTimeMillis.value,
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters,
                elevationGainMeters = elevationGainMeters,
                routePoints = _routePoints.value,
                nextSequenceNumber = currentSequenceNumber,
                lastSyncedPointIndex = lastSyncedPointIndex,
                hydrationSnapshot = hydrationEngine.exportSnapshot(),
                sensorSourceSnapshot = WearableManager.sourceCoordinator.exportSnapshot()
            )
        )
    }

    private fun recoverFromSnapshot() {
        if (_trackingState.value != TrackingState.IDLE) return
        val snapshot = WorkoutRepository.getActiveSnapshot() ?: run {
            stopSelf()
            return
        }
        if (snapshot.trackingState != TrackingState.TRACKING && snapshot.trackingState != TrackingState.PAUSED) {
            stopSelf()
            return
        }

        activityType = snapshot.activityType
        durationSeconds = snapshot.durationSeconds
        activeElapsedBaseMillis = snapshot.durationSeconds * 1000L
        activeSegmentStartElapsedMillis = if (snapshot.trackingState == TrackingState.TRACKING) {
            SystemClock.elapsedRealtime()
        } else {
            0L
        }
        distanceMeters = snapshot.distanceMeters
        elevationGainMeters = snapshot.elevationGainMeters
        lastValidPoint = null
        _activeClientSessionId.value = snapshot.clientSessionId
        _workoutStartTimeMillis.value = snapshot.startTimeMillis
        _routePoints.value = snapshot.routePoints
        currentSequenceNumber = snapshot.nextSequenceNumber
        lastSyncedPointIndex = snapshot.lastSyncedPointIndex
        announcedStartSessionId = snapshot.clientSessionId
        _isAudioCoachingEnabled.value = AudioCoachingManager.settings.value.enabled
        _trackingState.value = snapshot.trackingState

        snapshot.hydrationSnapshot?.let {
            hydrationEngine.restoreSnapshot(it)
            _hydrationNotificationBlocked.value = it.preference.enabled && !NotificationHelper.hasNotificationPermission(this)
        } ?: run {
            hydrationEngine.startSession(HydrationPreferencesManager.getPreference(activityType))
        }
        snapshot.sensorSourceSnapshot?.let {
            WearableManager.sourceCoordinator.restoreSnapshot(it)
        }

        startForegroundWithNotification()
        if (snapshot.trackingState == TrackingState.TRACKING) {
            acquireWakeLock()
            if (activityType.usesPhoneGps) {
                startLocationUpdates()
            }
            startTimer()
            startLiveSyncLoop()
        }
        recalculateMetrics()
    }

    private fun handleAudioCoachingToggle(enabled: Boolean) {
        _isAudioCoachingEnabled.value = enabled
        if (!enabled) {
            audioCoachEngine?.stopSpeaking()
        } else {
            val freq = AudioCoachingManager.settings.value.frequency
            if (freq.intervalMeters > 0) {
                lastAnnouncedDistanceStep = (distanceMeters / freq.intervalMeters).toInt()
            }
            if (freq.intervalSeconds > 0) {
                lastAnnouncedTimeStep = (durationSeconds / freq.intervalSeconds).toInt()
            }
        }
    }

    private fun startForegroundWithNotification() {
        createNotificationChannel()
        val notification = buildNotification()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            Log.d(GPS_TAG, "Foreground tracking service started (activity=${activityType.name})")
        } catch (e: Exception) {
            Log.w(GPS_TAG, "startForeground with location type failed: ${e.javaClass.simpleName}; retrying fallback")
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (fallbackErr: Exception) {
                Log.e(GPS_TAG, "startForeground fallback failed: ${fallbackErr.javaClass.simpleName}")
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && _trackingState.value == TrackingState.TRACKING) {
                delay(1000)
                durationSeconds = currentActiveSeconds()
                recalculateMetrics()
                if (durationSeconds % 3 == 0L) {
                    updateNotification()
                }
                if (durationSeconds % 5 == 0L) {
                    persistActiveSessionSnapshot()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val lm = locationManager
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val systemLocationOn = lm != null && runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
        val gpsProviderOn = lm != null && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val netProviderOn = lm != null && runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

        Log.d(
            GPS_TAG,
            "startLocationUpdates: fine=$hasFine coarse=$hasCoarse systemLocation=$systemLocationOn gpsProvider=$gpsProviderOn networkProvider=$netProviderOn fusedAvailable=${fusedLocationClient != null}"
        )

        if (!hasFine && !hasCoarse) {
            Log.w(GPS_TAG, "Location updates skipped: no location permission granted")
            return
        }
        if (!systemLocationOn) {
            Log.w(GPS_TAG, "Location updates skipped: system Location service disabled")
            return
        }

        // Primary: FusedLocationProviderClient (same high-accuracy provider Google Maps uses)
        val fused = fusedLocationClient
        if (fused != null) {
            try {
                fusedLocationCallback?.let { fused.removeLocationUpdates(it) }
                val priority = if (hasFine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                val request = LocationRequest.Builder(priority, 1500L)
                    .setMinUpdateIntervalMillis(1000L)
                    .setMinUpdateDistanceMeters(0f)
                    .setWaitForAccurateLocation(false)
                    .build()

                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        result.locations.forEach { loc ->
                            processIncomingLocation(loc, "fused")
                        }
                    }
                }
                fusedLocationCallback = callback
                fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
                Log.d(GPS_TAG, "FusedLocationProviderClient updates requested (priority=$priority)")

                fused.lastLocation.addOnSuccessListener { lastLoc ->
                    if (lastLoc != null) {
                        val ageMs = (System.currentTimeMillis() - lastLoc.time).coerceAtLeast(0L)
                        Log.d(GPS_TAG, "Fused lastLocation received (acc=${lastLoc.accuracy}m, ageMs=$ageMs)")
                        if (ageMs <= 30_000L && _trackingState.value == TrackingState.TRACKING && lastFixTimestampMillis == 0L) {
                            processIncomingLocation(lastLoc, "fused_last")
                        }
                    } else {
                        Log.d(GPS_TAG, "Fused lastLocation was null")
                    }
                }
            } catch (e: SecurityException) {
                Log.w(GPS_TAG, "FusedLocationProviderClient SecurityException: ${e.message}")
            } catch (e: Exception) {
                Log.w(GPS_TAG, "FusedLocationProviderClient failed: ${e.javaClass.simpleName}")
            }
        }

        // Secondary / Fallback: Android LocationManager (minDistance = 0f so initial fixes arrive immediately)
        if (lm != null) {
            try {
                if (hasFine && gpsProviderOn) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
                    Log.d(GPS_TAG, "LocationManager GPS_PROVIDER requested")
                }
                if (netProviderOn) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2500L, 0f, this, Looper.getMainLooper())
                    Log.d(GPS_TAG, "LocationManager NETWORK_PROVIDER requested")
                }
            } catch (e: SecurityException) {
                Log.w(GPS_TAG, "LocationManager SecurityException: ${e.message}")
            } catch (e: Exception) {
                Log.w(GPS_TAG, "LocationManager request failed: ${e.javaClass.simpleName}")
            }
        }
    }

    private fun stopLocationUpdates() {
        try {
            fusedLocationCallback?.let { cb ->
                fusedLocationClient?.removeLocationUpdates(cb)
            }
            fusedLocationCallback = null
        } catch (_: Exception) {}
        try {
            locationManager?.removeUpdates(this)
        } catch (_: Exception) {}
    }

    override fun onLocationChanged(location: Location) {
        val src = when (location.provider) {
            LocationManager.GPS_PROVIDER -> "gps"
            LocationManager.NETWORK_PROVIDER -> "network"
            else -> location.provider ?: "lm"
        }
        processIncomingLocation(location, src)
    }

    private fun processIncomingLocation(location: Location, sourceTag: String) {
        if (_trackingState.value != TrackingState.TRACKING || !activityType.usesPhoneGps) return

        val now = System.currentTimeMillis()
        val locTime = if (location.time > 0L) location.time else now
        val ageMs = (now - locTime).coerceAtLeast(0L)
        val accuracy = if (location.hasAccuracy()) location.accuracy else 99f

        Log.d(GPS_TAG, "Location callback: source=$sourceTag acc=${accuracy}m ageMs=$ageMs")

        if (sourceTag == "fused" || sourceTag == "gps") {
            lastGpsProviderFixMillis = now
        } else if (sourceTag == "network") {
            // Prefer Fused/GPS when active within the last 10s
            if ((now - lastGpsProviderFixMillis) <= 10_000L) {
                Log.d(GPS_TAG, "Rejected network fix: reason=gps_or_fused_active")
                return
            }
            if (accuracy > 65f) {
                Log.d(GPS_TAG, "Rejected network fix: reason=accuracy_too_coarse (${accuracy}m)")
                return
            }
        }

        lastReportedAccuracyMeters = accuracy
        lastFixTimestampMillis = now

        val pointTimestamp = maxOf(locTime, (lastValidPoint?.timestamp ?: 0L) + 1L).let { candidateTs ->
            // Reject genuinely stale cached fixes (>20s old when we already have a point)
            if (lastValidPoint != null && ageMs > 20_000L) {
                Log.d(GPS_TAG, "Rejected fix: reason=stale_location ageMs=$ageMs")
                recalculateMetrics()
                return
            }
            candidateTs
        }

        val candidatePoint = GpsPoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = if (location.hasAltitude()) location.altitude else 0.0,
            timestamp = pointTimestamp,
            accuracyMeters = accuracy,
            speedMps = if (location.hasSpeed()) location.speed else 0f,
            hasAltitude = location.hasAltitude()
        )

        val maxAcc = if (sourceTag == "network") {
            TrackingEngine.MAX_ACCEPTABLE_NETWORK_ACCURACY_METERS
        } else {
            TrackingEngine.MAX_ACCEPTABLE_GPS_ACCURACY_METERS
        }

        if (!TrackingEngine.isValidGpsUpdate(
                lastPoint = lastValidPoint,
                newPoint = candidatePoint,
                accuracyMeters = accuracy,
                maxAccuracyMeters = maxAcc,
                activityType = activityType
            )
        ) {
            val reason = when {
                accuracy <= 0f || accuracy > maxAcc -> "accuracy_above_threshold(${accuracy}m>${maxAcc}m)"
                lastValidPoint != null && candidatePoint.timestamp <= lastValidPoint!!.timestamp -> "non_monotonic_timestamp"
                else -> "implausible_speed_spike"
            }
            Log.d(GPS_TAG, "Rejected fix from $sourceTag: reason=$reason")
            recalculateMetrics()
            return
        }

        val prev = lastValidPoint
        if (prev != null) {
            val segment = TrackingEngine.calculateDistance(prev, candidatePoint)
            if (segment < TrackingEngine.MIN_SEGMENT_DISTANCE_METERS) {
                Log.d(GPS_TAG, "Skipped distance segment from $sourceTag: reason=below_min_segment (${segment}m)")
            } else if (TrackingEngine.isStationaryDrift(segment, candidatePoint.speedMps, accuracy)) {
                Log.d(GPS_TAG, "Skipped distance segment from $sourceTag: reason=stationary_drift (${segment}m, acc=${accuracy}m)")
            } else {
                distanceMeters += segment
                lastValidPoint = candidatePoint
                _routePoints.value = _routePoints.value + candidatePoint
            }
        } else {
            lastValidPoint = candidatePoint
            _routePoints.value = listOf(candidatePoint)
        }

        if (location.hasAltitude()) {
            val gain = TrackingEngine.calculatePositiveElevationDelta(
                lastAltitude = lastReliableAltitude,
                newAltitude = location.altitude,
                hasAltitude = location.hasAltitude(),
                accuracyMeters = accuracy
            )
            if (gain > 0.0) {
                elevationGainMeters += gain
            }
            if (accuracy <= 25f) {
                lastReliableAltitude = location.altitude
            }
        }

        lastSpeedMps = if (location.hasSpeed() && location.speed >= 0f) location.speed else 0f

        recalculateMetrics()
    }

    override fun onProviderEnabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER && _trackingState.value == TrackingState.TRACKING && activityType.usesPhoneGps) {
            startLocationUpdates()
            recalculateMetrics()
        }
    }

    override fun onProviderDisabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) {
            lastSpeedMps = 0f
            recalculateMetrics()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

    private fun recalculateMetrics() {
        val now = System.currentTimeMillis()
        val fixAge = if (lastFixTimestampMillis > 0L) (now - lastFixTimestampMillis) else Long.MAX_VALUE
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasAnyLocationPerm = hasFine || hasCoarse
        val isLocationOn = locationManager?.let { lm ->
            runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
        } ?: false

        val searchingElapsed = if (searchingStartedElapsedMillis > 0L) {
            (SystemClock.elapsedRealtime() - searchingStartedElapsedMillis).coerceAtLeast(0L)
        } else {
            0L
        }

        val accuracyLevel = if (activityType.usesPhoneGps) {
            TrackingEngine.classifyGpsAccuracy(lastReportedAccuracyMeters, isLocationOn, fixAge)
        } else {
            GpsAccuracyLevel.UNAVAILABLE
        }

        val connectionStatus = if (activityType.usesPhoneGps) {
            TrackingEngine.resolveGpsConnectionStatus(
                hasLocationPermission = hasAnyLocationPerm,
                isLocationEnabled = isLocationOn,
                accuracyMeters = lastReportedAccuracyMeters,
                lastFixAgeMs = fixAge,
                searchingElapsedMs = searchingElapsed
            )
        } else {
            GpsConnectionStatus.UNAVAILABLE
        }

        val diagnosticMsg = when (connectionStatus) {
            GpsConnectionStatus.PERMISSION_REQUIRED -> "Grant Precise Location permission to record route and distance."
            GpsConnectionStatus.LOCATION_DISABLED -> "Turn on device Location in system settings."
            GpsConnectionStatus.UNAVAILABLE -> if (!hasFine) {
                "Precise location is off; enable Precise Location for GPS."
            } else {
                "No GPS fix yet — move to an open area with sky view."
            }
            GpsConnectionStatus.WEAK -> "Weak GPS accuracy (±${lastReportedAccuracyMeters?.toInt() ?: 0}m)."
            GpsConnectionStatus.SEARCHING -> if (!hasFine) "Using coarse fallback — enable Precise Location." else null
            GpsConnectionStatus.CONNECTED -> null
        }

        val currentSpeedKmh = if (activityType.usesPhoneGps && fixAge <= 12_000L && lastSpeedMps >= 0.3f) {
            lastSpeedMps * 3.6f
        } else {
            0f
        }

        val averageSpeedKmh = TrackingEngine.calculateAverageSpeedKmh(distanceMeters, durationSeconds)
        val pace = TrackingEngine.calculatePaceSecondsPerKm(distanceMeters, durationSeconds)
        val estimatedCalories = TrackingEngine.calculateCalories(activityType, durationSeconds)
        val phoneSteps = stepTracker?.getCurrentSessionStepsOrNull()
        val coordinator = WearableManager.sourceCoordinator
        coordinator.setPhoneStepSensorAvailable(phoneSteps != null)
        if (phoneSteps != null) {
            coordinator.onPhoneStepSample(phoneSteps, now)
        }
        val telemetry = coordinator.getTelemetry(estimatedCalories, now)
        val hr = telemetry.heartRateBpm ?: WearableManager.currentHeartRate.value
        val hrZone = TrackingEngine.determineHeartRateZone(hr)
        val hrSourceLabel = if (telemetry.heartRateBpm != null) {
            telemetry.heartRateSourceLabel
        } else if (hr != null) {
            WearableManager.activeDevice.value?.name ?: "Watch"
        } else {
            "Heart Rate Unavailable"
        }
        val currentSteps = if (phoneSteps != null || coordinator.isWatchStepsFresh(now)) telemetry.steps else null
        val stepLabel = telemetry.stepsSourceLabel
        val source = telemetry.bannerText
        val calories = telemetry.calories

        // Evaluate optional planned route progress & turn navigation without overriding actual GPS tracking
        val activeRoute = RoutePlannerManager.selectedRoute.value
        val latestPoint = lastValidPoint
        if (activeRoute == null || latestPoint == null) {
            _routeFollowProgress.value = RouteProgressCalculator.evaluateRouteProgress(latestPoint, activeRoute)
        } else if (latestPoint.timestamp != lastNavEvaluatedFixTimeMillis) {
            lastNavEvaluatedFixTimeMillis = latestPoint.timestamp
            val navTick = routeNavigationTracker.evaluateFix(
                currentPosition = latestPoint,
                accuracyMeters = lastReportedAccuracyMeters,
                route = activeRoute,
                nowMillis = now
            )
            _routeFollowProgress.value = navTick.progress
            val spokenCue = navTick.spokenCue
            if (!spokenCue.isNullOrBlank() &&
                _isAudioCoachingEnabled.value &&
                _trackingState.value == TrackingState.TRACKING &&
                (now - lastNavCueTimeMillis) >= 8_000L
            ) {
                lastNavCueTimeMillis = now
                audioCoachEngine?.speak(spokenCue)
            }
        } else if (activeRoute.id != _routeFollowProgress.value.plannedRoute?.id) {
            // Route swapped/recalculated mid-session
            routeNavigationTracker.reset(activeRoute)
            _routeFollowProgress.value = routeNavigationTracker.evaluateFix(
                currentPosition = latestPoint,
                accuracyMeters = lastReportedAccuracyMeters,
                route = activeRoute,
                nowMillis = now
            ).progress
        }

        val metrics = LiveMetrics(
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            currentSpeedKmh = currentSpeedKmh,
            averageSpeedKmh = averageSpeedKmh,
            averagePaceSecondsPerKm = pace,
            calories = calories,
            heartRate = hr,
            heartRateZone = hrZone,
            heartRateSourceLabel = hrSourceLabel,
            steps = currentSteps,
            stepsSourceLabel = stepLabel,
            elevationGainMeters = if (elevationGainMeters >= 1.0) elevationGainMeters else null,
            sourceDeviceName = source,
            watchSourceStatus = telemetry.status,
            watchStatusBanner = telemetry.bannerText,
            caloriesSourceLabel = telemetry.caloriesSourceLabel,
            gpsSourceLabel = telemetry.gpsSourceLabel,
            distanceSourceLabel = telemetry.distanceSourceLabel,
            gpsAccuracyMeters = lastReportedAccuracyMeters,
            gpsAccuracyLevel = accuracyLevel,
            gpsConnectionStatus = connectionStatus,
            gpsDiagnosticMessage = diagnosticMsg,
            isGpsEnabled = isLocationOn,
            isBackgroundTrackingActive = _trackingState.value == TrackingState.TRACKING
        )
        _liveMetrics.value = metrics

        checkMilestoneTriggers(metrics)
        evaluateHydrationReminders()
    }

    private fun updateHydrationProgress() {
        _hydrationProgress.value = hydrationEngine.getProgressStatus(
            activeSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            isPaused = _trackingState.value == TrackingState.PAUSED
        )
    }

    private fun evaluateHydrationReminders() {
        val isTracking = _trackingState.value == TrackingState.TRACKING
        if (isTracking) {
            val event = hydrationEngine.evaluate(
                activeSeconds = durationSeconds,
                distanceMeters = distanceMeters,
                isTracking = true
            )
            if (event != null) {
                _activeHydrationPrompt.value = event
                val delivered = NotificationHelper.showHydrationReminderNotification(
                    context = this,
                    title = event.title,
                    message = event.message
                )
                _hydrationNotificationBlocked.value = !delivered
                persistActiveSessionSnapshot()
            }
        }
        updateHydrationProgress()
    }

    private fun checkMilestoneTriggers(metrics: LiveMetrics) {
        if (!_isAudioCoachingEnabled.value || _trackingState.value != TrackingState.TRACKING) return

        val frequency = AudioCoachingManager.settings.value.frequency
        when (frequency.type) {
            AnnouncementType.DISTANCE -> {
                if (frequency.intervalMeters > 0) {
                    val step = (distanceMeters / frequency.intervalMeters).toInt()
                    if (step > lastAnnouncedDistanceStep) {
                        lastAnnouncedDistanceStep = step
                        milestoneCount++
                        val msg = AudioCoachingMessageBuilder.buildIntervalMessage(activityType, metrics, milestoneCount)
                        audioCoachEngine?.speak(msg)
                    }
                }
            }
            AnnouncementType.TIME -> {
                if (frequency.intervalSeconds > 0) {
                    val step = (durationSeconds / frequency.intervalSeconds).toInt()
                    if (step > lastAnnouncedTimeStep) {
                        lastAnnouncedTimeStep = step
                        milestoneCount++
                        val msg = AudioCoachingMessageBuilder.buildIntervalMessage(activityType, metrics, milestoneCount)
                        audioCoachEngine?.speak(msg)
                    }
                }
            }
        }
    }

    private fun buildNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val metrics = _liveMetrics.value
        val hrText = if (metrics.heartRate != null) " • ${metrics.heartRate} bpm" else ""
        val contentText = if (activityType.usesPhoneGps) {
            "${metrics.formattedDuration} | ${metrics.formattedDistanceKm} km | Pace: ${metrics.formattedPace}$hrText"
        } else {
            "${metrics.formattedDuration} | ${activityType.displayName}$hrText"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("KINETRA — ${activityType.displayName}")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_kinetra_notification)
            .setColor(0xFF800020.toInt())
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.notify(NOTIFICATION_ID, buildNotification())
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Live Sports Tracking",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows real-time live metrics and duration during sports workouts"
                    setShowBadge(false)
                }
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.createNotificationChannel(channel)
            } catch (_: Exception) {}
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        timerJob?.cancel()
        timerJob = null
        stopLocationUpdates()
        stepTracker?.stopSession()
        releaseWakeLock()
        audioCoachEngine?.shutdown()
        audioCoachEngine = null
        super.onDestroy()
    }
}
