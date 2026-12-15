package com.kinetra.app.ui.tracking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.kinetra.app.tracking.hydration.HydrationProgressStatus
import com.kinetra.app.tracking.hydration.HydrationReminderMode
import com.kinetra.app.tracking.hydration.HydrationSportPreference
import com.kinetra.app.tracking.hydration.HydrationTriggerEvent
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsAccuracyLevel
import com.kinetra.app.tracking.model.GpsConnectionStatus
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.LiveMetrics
import com.kinetra.app.tracking.model.TrackingState
import com.kinetra.app.tracking.route.PlannedRoute
import com.kinetra.app.tracking.route.RouteFollowProgress
import com.kinetra.app.ui.notifications.NotificationHelper
import com.kinetra.app.ui.routes.KinetraMapLibreView
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.MotionReading
import java.util.Locale

@Composable
fun LiveTrackingScreen(
    viewModel: LiveTrackingViewModel,
    onBack: () -> Unit,
    onDevicesClick: () -> Unit
) {
    val context = LocalContext.current

    val selectedActivity by viewModel.selectedActivity.collectAsState()
    val trackingState by viewModel.trackingState.collectAsState()
    val metrics by viewModel.liveMetrics.collectAsState()
    val routePoints by viewModel.routePoints.collectAsState()
    val routeFollowProgress by viewModel.routeFollowProgress.collectAsState()
    val savedRoutes by viewModel.savedRoutes.collectAsState()
    val selectedRoute by viewModel.selectedRoute.collectAsState()
    val isPhoneFallback by viewModel.isUsingPhoneFallback.collectAsState()
    val liveMotion by viewModel.liveMotion.collectAsState()
    val isAudioCoachingEnabled by viewModel.isAudioCoachingEnabled.collectAsState()
    val wearableNotice by viewModel.wearableDisconnectNotice.collectAsState()
    val routeRecalcStatus by viewModel.routeRecalcStatus.collectAsState()
    val isRecalculatingRoute by viewModel.isRecalculatingRoute.collectAsState()
    val hydrationPrefs by viewModel.hydrationPreferences.collectAsState()
    val hydrationProgress by viewModel.hydrationProgress.collectAsState()
    val activeHydrationPrompt by viewModel.activeHydrationPrompt.collectAsState()
    val hydrationNotificationBlocked by viewModel.hydrationNotificationBlocked.collectAsState()

    var hasNotifPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || NotificationHelper.hasNotificationPermission(context)
    }

    var showStopDialog by remember { mutableStateOf(false) }
    var showRoutePickerDialog by remember { mutableStateOf(false) }
    var showManualEntryDialog by remember { mutableStateOf(false) }
    var manualSavedMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            if (trackingState == TrackingState.FINISHED) {
                viewModel.resetTracking()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fineGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted || !selectedActivity.usesPhoneGps) {
            hasNotifPerm = NotificationHelper.hasNotificationPermission(context)
            viewModel.startTracking(context)
        }
    }

    val currentHydrationPref = hydrationPrefs[selectedActivity] ?: HydrationSportPreference.defaultFor(selectedActivity)

    LiveTrackingContent(
        selectedActivity = selectedActivity,
        trackingState = trackingState,
        metrics = metrics,
        routePoints = routePoints,
        plannedRoute = selectedRoute,
        routeFollowProgress = routeFollowProgress,
        isPhoneFallback = isPhoneFallback,
        liveMotion = liveMotion,
        isAudioCoachingEnabled = isAudioCoachingEnabled,
        wearableNotice = wearableNotice,
        manualSavedMessage = manualSavedMessage,
        routeRecalcStatus = routeRecalcStatus,
        isRecalculatingRoute = isRecalculatingRoute,
        hydrationPreference = currentHydrationPref,
        hydrationProgress = hydrationProgress,
        activeHydrationPrompt = activeHydrationPrompt,
        hasNotificationPermission = hasNotifPerm,
        hydrationNotificationBlocked = hydrationNotificationBlocked,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onToggleHydrationEnabled = { viewModel.setHydrationEnabled(it) },
        onSelectHydrationMode = { viewModel.setHydrationMode(it) },
        onSelectHydrationTimeMinutes = { viewModel.setHydrationTimeMinutes(it) },
        onSelectHydrationDistanceKm = { viewModel.setHydrationDistanceKm(it) },
        onAcknowledgeHydration = { viewModel.acknowledgeHydration(context) },
        onSnoozeHydration = { viewModel.snoozeHydration(context) },
        onDismissWearableNotice = { viewModel.dismissWearableNotice() },
        onDismissManualMessage = { manualSavedMessage = null },
        onDismissRecalcStatus = { viewModel.dismissRouteRecalcStatus() },
        onRecalculateRoute = { viewModel.recalculateActiveRoute() },
        onToggleAudioCoaching = { viewModel.toggleAudioCoaching(context) },
        onBack = {
            if (trackingState == TrackingState.FINISHED) {
                viewModel.resetTracking()
            }
            onBack()
        },
        onDevicesClick = onDevicesClick,
        onSelectActivity = { viewModel.setActivity(it) },
        onOpenRoutePicker = { showRoutePickerDialog = true },
        onOpenManualEntry = { showManualEntryDialog = true },
        onStartClick = {
            if (!selectedActivity.usesPhoneGps) {
                // Indoor or Swimming timer can start directly without GPS permission
                viewModel.startTracking(context)
            } else {
                val finePerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                val stepPermMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    (selectedActivity == ActivityType.WALKING || selectedActivity == ActivityType.RUNNING) &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED

                if (finePerm == PackageManager.PERMISSION_GRANTED && !stepPermMissing) {
                    viewModel.startTracking(context)
                } else {
                    val perms = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    permissionLauncher.launch(perms.toTypedArray())
                }
            }
        },
        onPauseClick = { viewModel.pauseTracking(context) },
        onResumeClick = { viewModel.resumeTracking(context) },
        onFinishRequest = { showStopDialog = true },
        onResetClick = { viewModel.resetTracking() },
        onDoneClick = {
            viewModel.resetTracking()
            onBack()
        }
    )

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = {
                Text(
                    text = "Finish Workout?",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you ready to complete and save this ${selectedActivity.displayName} session to your history?",
                    color = TextGray
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        viewModel.stopTracking(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Text("Complete & Save", color = OnAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            showStopDialog = false
                            viewModel.discardTracking(context)
                        }
                    ) {
                        Text("Discard", color = KinetraBurgundy, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { showStopDialog = false }) {
                        Text("Continue", color = TextGray, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            containerColor = CardBackgroundElevated
        )
    }

    if (showRoutePickerDialog) {
        RoutePlannerPickerDialog(
            savedRoutes = savedRoutes,
            selectedRoute = selectedRoute,
            onDismiss = { showRoutePickerDialog = false },
            onSelectRoute = { route ->
                viewModel.selectPlannedRoute(route)
                showRoutePickerDialog = false
            },
            onCreateLoop = { name, distanceKm ->
                viewModel.createCustomLoopRoute(name, distanceKm)
                showRoutePickerDialog = false
            }
        )
    }

    if (showManualEntryDialog) {
        ManualIndoorOrSwimDialog(
            defaultActivity = if (!selectedActivity.usesPhoneGps) selectedActivity else ActivityType.INDOOR_WORKOUT,
            onDismiss = { showManualEntryDialog = false },
            onSave = { act, distKm, mins ->
                val saved = viewModel.saveManualIndoorOrSwimWorkout(act, distKm, mins)
                showManualEntryDialog = false
                if (saved != null) {
                    manualSavedMessage = "Saved ${act.displayName}: ${String.format(Locale.US, "%.2f", distKm)} km (${mins}m) to History."
                }
            }
        )
    }
}

@Composable
internal fun LiveTrackingContent(
    selectedActivity: ActivityType,
    trackingState: TrackingState,
    metrics: LiveMetrics,
    routePoints: List<GpsPoint>,
    plannedRoute: PlannedRoute? = null,
    routeFollowProgress: RouteFollowProgress = RouteFollowProgress(),
    isPhoneFallback: Boolean,
    liveMotion: MotionReading?,
    isAudioCoachingEnabled: Boolean = false,
    wearableNotice: String? = null,
    manualSavedMessage: String? = null,
    routeRecalcStatus: String? = null,
    isRecalculatingRoute: Boolean = false,
    hydrationPreference: HydrationSportPreference = HydrationSportPreference(),
    hydrationProgress: HydrationProgressStatus = HydrationProgressStatus(),
    activeHydrationPrompt: HydrationTriggerEvent? = null,
    hasNotificationPermission: Boolean = true,
    hydrationNotificationBlocked: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
    onToggleHydrationEnabled: (Boolean) -> Unit = {},
    onSelectHydrationMode: (HydrationReminderMode) -> Unit = {},
    onSelectHydrationTimeMinutes: (Int) -> Unit = {},
    onSelectHydrationDistanceKm: (Double) -> Unit = {},
    onAcknowledgeHydration: () -> Unit = {},
    onSnoozeHydration: () -> Unit = {},
    onDismissWearableNotice: () -> Unit = {},
    onDismissManualMessage: () -> Unit = {},
    onDismissRecalcStatus: () -> Unit = {},
    onRecalculateRoute: () -> Unit = {},
    onToggleAudioCoaching: () -> Unit = {},
    onBack: () -> Unit,
    onDevicesClick: () -> Unit,
    onSelectActivity: (ActivityType) -> Unit,
    onOpenRoutePicker: () -> Unit = {},
    onOpenManualEntry: () -> Unit = {},
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishRequest: () -> Unit,
    onResetClick: () -> Unit,
    onDoneClick: () -> Unit
) {
    var isLocked by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1015))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Activity Title + Source Indicator + Audio Coach Toggle + Devices Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val activityIcon = when (selectedActivity) {
                        ActivityType.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
                        ActivityType.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
                        ActivityType.SWIMMING -> Icons.Filled.Pool
                        ActivityType.INDOOR_WORKOUT, ActivityType.GENERAL_WORKOUT -> Icons.Filled.FitnessCenter
                        ActivityType.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
                    }
                    Icon(
                        imageVector = activityIcon,
                        contentDescription = selectedActivity.displayName,
                        tint = KinetraBurgundy,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = selectedActivity.displayName,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = metrics.sourceDeviceName,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onToggleAudioCoaching,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAudioCoachingEnabled) KinetraBurgundy.copy(alpha = 0.25f)
                                else Color(0xFF1E212B)
                            )
                            .border(
                                1.dp,
                                if (isAudioCoachingEnabled) KinetraBurgundy.copy(alpha = 0.6f)
                                else Color(0xFF2A2D38),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isAudioCoachingEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (isAudioCoachingEnabled) "Audio Coaching Active" else "Audio Coaching Muted",
                            tint = if (isAudioCoachingEnabled) KinetraBurgundy else Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDevicesClick,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Watch,
                            contentDescription = "Connected Devices",
                            tint = if (!isPhoneFallback) AthleticGreen else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Activity Selector & Route Selector (Visible before workout starts)
            if (trackingState == TrackingState.IDLE) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActivityType.entries.forEach { act ->
                            val isSel = selectedActivity == act
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (isSel) KinetraBurgundy else Color(0xFF1C1E26))
                                    .border(
                                        1.dp,
                                        if (isSel) KinetraBurgundy else Color(0xFF2A2D38),
                                        RoundedCornerShape(50.dp)
                                    )
                                    .clickable { onSelectActivity(act) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = act.displayName,
                                    color = if (isSel) Color.White else Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (selectedActivity.usesPhoneGps) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF171922))
                                .border(1.dp, Color(0xFF282B36), RoundedCornerShape(12.dp))
                                .clickable { onOpenRoutePicker() }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Route,
                                    contentDescription = null,
                                    tint = KinetraBurgundy,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = plannedRoute?.let {
                                        "Route: ${it.name} (${String.format(Locale.US, "%.1f", it.totalDistanceMeters / 1000.0)} km)"
                                    } ?: "Free Workout (Optional: Select Planned Route)",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "Change",
                                color = KinetraBurgundy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        // Honest notice for Indoor Treadmill / Swimming
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E141A))
                                .border(1.dp, KinetraBurgundy.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedActivity == ActivityType.SWIMMING) {
                                    "Phone GPS doesn't track pool laps. Use timer or log swim distance manually."
                                } else {
                                    "Indoor workout: log treadmill/bike distance manually."
                                },
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Log Manual",
                                color = KinetraBurgundy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onOpenManualEntry() }
                            )
                        }
                    }

                    HydrationSetupCard(
                        activityType = selectedActivity,
                        preference = hydrationPreference,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onToggleEnabled = onToggleHydrationEnabled,
                        onSelectMode = onSelectHydrationMode,
                        onSelectTimeMinutes = onSelectHydrationTimeMinutes,
                        onSelectDistanceKm = onSelectHydrationDistanceKm
                    )
                }
            }

            // Subtle non-blocking notification if wearable disconnected mid-workout
            wearableNotice?.let { notice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF281A10))
                        .border(1.dp, AthleticAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice,
                        color = AthleticAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss",
                        tint = AthleticAmber,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onDismissWearableNotice() }
                    )
                }
            }

            manualSavedMessage?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AthleticGreen.copy(alpha = 0.16f))
                        .border(1.dp, AthleticGreen.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = AthleticGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = AthleticGreen, modifier = Modifier.size(16.dp).clickable { onDismissManualMessage() })
                }
            }

            activeHydrationPrompt?.let { prompt ->
                HydrationActivePromptBanner(
                    event = prompt,
                    onGotIt = onAcknowledgeHydration,
                    onSnooze = onSnoozeHydration
                )
            }

            // Route Navigation Turn Instruction or Off-Route Banner
            if (plannedRoute != null && selectedActivity.usesPhoneGps) {
                val showOffRoute = routeFollowProgress.isOffRoute || !routeRecalcStatus.isNullOrBlank()
                val nextInstr = routeFollowProgress.nextInstructionText
                val nextTurnDist = routeFollowProgress.distanceToNextTurnMeters
                if (showOffRoute || !nextInstr.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (routeFollowProgress.isOffRoute) Color(0xFF2B1810) else Color(0xFF141824))
                            .border(
                                1.dp,
                                if (routeFollowProgress.isOffRoute) AthleticAmber.copy(alpha = 0.65f) else KinetraBurgundy.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (routeFollowProgress.isOffRoute) Icons.Filled.Warning else Icons.Filled.Navigation,
                                contentDescription = null,
                                tint = if (routeFollowProgress.isOffRoute) AthleticAmber else Color(0xFFFFD54F),
                                modifier = Modifier.size(16.dp)
                            )
                            val bannerText = when {
                                !routeRecalcStatus.isNullOrBlank() -> routeRecalcStatus
                                routeFollowProgress.isOffRoute -> {
                                    val offM = routeFollowProgress.distanceFromRouteMeters?.toInt() ?: 0
                                    "Off route (${offM}m away) — recording continues"
                                }
                                !nextInstr.isNullOrBlank() && nextTurnDist != null -> {
                                    val distLabel = if (nextTurnDist >= 1000.0) {
                                        String.format(Locale.US, "%.1f km", nextTurnDist / 1000.0)
                                    } else {
                                        "${nextTurnDist.toInt()}m"
                                    }
                                    "In $distLabel: $nextInstr"
                                }
                                else -> nextInstr.orEmpty()
                            }
                            Text(
                                text = bannerText,
                                color = if (routeFollowProgress.isOffRoute) AthleticAmber else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2
                            )
                        }
                        if (routeFollowProgress.isOffRoute) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRecalculatingRoute) "Routing…" else "Recalculate",
                                color = Color(0xFFFFD54F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable(enabled = !isRecalculatingRoute) { onRecalculateRoute() }
                            )
                        } else if (!routeRecalcStatus.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(15.dp).clickable { onDismissRecalcStatus() }
                            )
                        }
                    }
                }
            }

            // Interactive MapLibre Street Map showing Planned Route + Live Travelled GPS Trail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF161820))
                    .border(1.dp, Color(0xFF242732), RoundedCornerShape(22.dp))
            ) {
                val liveMarkers = remember(plannedRoute, routePoints) {
                    buildList {
                        plannedRoute?.waypoints?.firstOrNull()?.let { add("start" to it) }
                        if (plannedRoute != null && !plannedRoute.isCircular && plannedRoute.waypoints.size > 1) {
                            add("end" to plannedRoute.waypoints.last())
                        }
                        routePoints.lastOrNull()?.let { add("user" to it) }
                            ?: routePoints.firstOrNull()?.let { add("start" to it) }
                    }
                }
                KinetraMapLibreView(
                    plannedPoints = plannedRoute?.waypoints.orEmpty(),
                    travelledPoints = routePoints,
                    markers = liveMarkers,
                    centerHint = routePoints.lastOrNull() ?: plannedRoute?.waypoints?.firstOrNull(),
                    isPlannedDashed = true,
                    showZoomControls = true,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left GPS signal quality indicator pill
                val pillContext = LocalContext.current
                val hasAnyLocationPerm = remember(trackingState, metrics.gpsConnectionStatus) {
                    ContextCompat.checkSelfPermission(pillContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(pillContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                }
                val isSystemLocationOn = remember(trackingState, metrics.isGpsEnabled) {
                    val lm = pillContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    lm != null && runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
                }

                val (gpsDotColor, gpsLabel) = when {
                    !selectedActivity.usesPhoneGps -> Color(0xFF8E8E93) to "Indoor / Timer Mode"
                    trackingState == TrackingState.IDLE && !hasAnyLocationPerm -> Color(0xFFE53935) to GpsConnectionStatus.PERMISSION_REQUIRED.label
                    trackingState == TrackingState.IDLE && !isSystemLocationOn -> Color(0xFFE53935) to GpsConnectionStatus.LOCATION_DISABLED.label
                    trackingState == TrackingState.IDLE -> Color(0xFF2EA067) to "Phone GPS Ready"
                    metrics.gpsConnectionStatus == GpsConnectionStatus.PERMISSION_REQUIRED -> Color(0xFFE53935) to GpsConnectionStatus.PERMISSION_REQUIRED.label
                    metrics.gpsConnectionStatus == GpsConnectionStatus.LOCATION_DISABLED -> Color(0xFFE53935) to GpsConnectionStatus.LOCATION_DISABLED.label
                    metrics.gpsConnectionStatus == GpsConnectionStatus.CONNECTED -> Color(0xFF2EA067) to "GPS connected (${metrics.formattedGpsAccuracy})"
                    metrics.gpsConnectionStatus == GpsConnectionStatus.WEAK -> Color(0xFFD98B2B) to "GPS signal weak (${metrics.formattedGpsAccuracy})"
                    metrics.gpsConnectionStatus == GpsConnectionStatus.UNAVAILABLE -> Color(0xFFE53935) to GpsConnectionStatus.UNAVAILABLE.label
                    else -> Color(0xFFD98B2B) to GpsConnectionStatus.SEARCHING.label
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color(0xFF0F1015).copy(alpha = 0.88f))
                            .border(1.dp, Color(0xFF2A2D38), RoundedCornerShape(50.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(gpsDotColor)
                            )
                            Text(
                                text = gpsLabel,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (selectedActivity.usesPhoneGps && trackingState != TrackingState.IDLE) {
                        metrics.gpsDiagnosticMessage?.let { diag ->
                            Text(
                                text = diag,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F1015).copy(alpha = 0.82f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Top-right Planned Route Progress Pill (only when a planned route is active)
                if (plannedRoute != null && selectedActivity.usesPhoneGps) {
                    val progressText = when {
                        routeFollowProgress.hasReliableFix && routeFollowProgress.remainingRouteMeters != null -> {
                            val remKm = String.format(Locale.US, "%.2f km left", routeFollowProgress.remainingRouteMeters / 1000.0)
                            if (routeFollowProgress.isOffRoute) "Off Route · $remKm" else remKm
                        }
                        else -> String.format(Locale.US, "Plan: %.2f km", plannedRoute.totalDistanceMeters / 1000.0)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color(0xFF0F1015).copy(alpha = 0.88f))
                            .border(
                                1.dp,
                                if (routeFollowProgress.isOffRoute) Color(0xFFD98B2B) else Color(0xFFFFC107).copy(alpha = 0.55f),
                                RoundedCornerShape(50.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = progressText,
                            color = if (routeFollowProgress.isOffRoute) Color(0xFFFFB74D) else Color(0xFFFFD54F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Telemetry Stats Group (100% Honest Metrics - Zero Fabricated Figures)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (selectedActivity.usesPhoneGps) metrics.formattedDistanceKm else "--",
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )
                    if (selectedActivity.usesPhoneGps) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "km",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Metrics Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = metrics.formattedDuration,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text("Time", color = KinetraTextMuted, fontSize = 11.sp)
                    }

                    if (selectedActivity == ActivityType.CYCLING) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = metrics.formattedAverageSpeed,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("Avg Speed", color = KinetraTextMuted, fontSize = 11.sp)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = metrics.formattedPace,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("Avg Pace", color = KinetraTextMuted, fontSize = 11.sp)
                        }
                    }

                    if (selectedActivity == ActivityType.WALKING) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = metrics.steps?.toString() ?: "--",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Steps • ${metrics.stepsSourceLabel}",
                                color = KinetraTextMuted,
                                fontSize = 10.sp
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = metrics.formattedElevation,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("Elevation", color = KinetraTextMuted, fontSize = 11.sp)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (metrics.heartRate != null) "${metrics.heartRate} bpm" else "-- bpm",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (metrics.heartRate != null) {
                                "HR • ${metrics.heartRateSourceLabel}"
                            } else {
                                "Heart Rate Unavailable"
                            },
                            color = KinetraTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }

                if (trackingState == TrackingState.TRACKING || trackingState == TrackingState.PAUSED) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HydrationActiveStatusPill(
                        status = hydrationProgress,
                        notificationBlocked = hydrationNotificationBlocked
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Controls: Lock Button (Left), Circular Burgundy Pause/Play (Center), Stop/Done (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C1E26))
                        .border(1.dp, Color(0xFF2A2D38), CircleShape)
                        .clickable { isLocked = !isLocked },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = "Lock",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(KinetraBurgundy)
                        .clickable(enabled = !isLocked) {
                            when (trackingState) {
                                TrackingState.IDLE -> onStartClick()
                                TrackingState.TRACKING -> onPauseClick()
                                TrackingState.PAUSED -> onResumeClick()
                                TrackingState.FINISHED -> onStartClick()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val icon = when (trackingState) {
                        TrackingState.TRACKING -> Icons.Filled.Pause
                        TrackingState.PAUSED -> Icons.Filled.PlayArrow
                        TrackingState.IDLE -> Icons.Filled.PlayArrow
                        TrackingState.FINISHED -> Icons.Filled.Refresh
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Control",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1C1E26))
                        .border(1.dp, Color(0xFF2A2D38), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isLocked) {
                            if (trackingState == TrackingState.FINISHED) {
                                onDoneClick()
                            } else {
                                onFinishRequest()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Stop",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (trackingState == TrackingState.IDLE) "Phone-only tracking ready (wearable optional)" else "Tap Stop or swipe to finish session",
                color = KinetraTextMuted,
                fontSize = 11.sp,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clickable { if (trackingState != TrackingState.IDLE) onFinishRequest() }
            )
        }
    }
}

@Composable
private fun LiveRouteCanvas(
    route: List<GpsPoint>,
    plannedRoute: PlannedRoute?,
    gridColor: Color,
    routeColor: Color,
    plannedRouteColor: Color,
    startColor: Color,
    modifier: Modifier = Modifier
) {
    val plannedPoints = plannedRoute?.waypoints.orEmpty()

    Canvas(modifier = modifier) {
        val step = 36.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }

        val combined = route + plannedPoints
        if (combined.size < 2) {
            drawCircle(
                color = routeColor.copy(alpha = 0.18f),
                radius = 44.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = routeColor.copy(alpha = 0.08f),
                radius = 22.dp.toPx(),
                center = center
            )
            drawCircle(
                color = routeColor,
                radius = 5.5.dp.toPx(),
                center = center
            )
            return@Canvas
        }

        val minLat = combined.minOf { it.latitude }
        val maxLat = combined.maxOf { it.latitude }
        val minLon = combined.minOf { it.longitude }
        val maxLon = combined.maxOf { it.longitude }

        val latSpan = (maxLat - minLat).coerceAtLeast(0.0002)
        val lonSpan = (maxLon - minLon).coerceAtLeast(0.0002)

        val padding = 36.dp.toPx()
        val drawW = size.width - padding * 2
        val drawH = size.height - padding * 2

        fun project(pt: GpsPoint): Offset {
            val normX = padding + ((pt.longitude - minLon) / lonSpan).toFloat() * drawW
            val normY = padding + (1f - ((pt.latitude - minLat) / latSpan).toFloat()) * drawH
            return Offset(normX, normY)
        }

        // 1. Draw Planned Reference Route (Dashed Amber line)
        if (plannedPoints.size >= 2) {
            val projectedPlan = plannedPoints.map(::project)
            val planPath = Path().apply {
                moveTo(projectedPlan.first().x, projectedPlan.first().y)
                for (i in 1 until projectedPlan.size) {
                    lineTo(projectedPlan[i].x, projectedPlan[i].y)
                }
            }
            drawPath(
                path = planPath,
                color = plannedRouteColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )
            drawCircle(color = plannedRouteColor, radius = 4.dp.toPx(), center = projectedPlan.last())
        }

        // 2. Draw Actual Travelled GPS Path (Solid Burgundy line + position dot)
        if (route.size >= 2) {
            val projectedActual = route.map(::project)
            val actualPath = Path().apply {
                moveTo(projectedActual.first().x, projectedActual.first().y)
                for (i in 1 until projectedActual.size) {
                    lineTo(projectedActual[i].x, projectedActual[i].y)
                }
            }
            drawPath(
                path = actualPath,
                color = routeColor,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(color = startColor, radius = 5.5.dp.toPx(), center = projectedActual.first())
            drawStickManAt(projectedActual.last(), routeColor)
        } else if (route.size == 1) {
            val pos = project(route.first())
            drawStickManAt(pos, routeColor)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStickManAt(
    anchor: Offset,
    color: Color
) {
    val h = 22.dp.toPx()
    val w = 16.dp.toPx()
    val top = anchor.y - h
    val cx = anchor.x
    val stroke = 2.2.dp.toPx()

    drawCircle(color = color, radius = 2.6.dp.toPx(), center = Offset(cx, top + h * 0.16f))
    drawLine(color, Offset(cx, top + h * 0.28f), Offset(cx, top + h * 0.60f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(cx - w * 0.32f, top + h * 0.44f), Offset(cx, top + h * 0.36f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, top + h * 0.36f), Offset(cx + w * 0.32f, top + h * 0.42f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, top + h * 0.60f), Offset(cx - w * 0.28f, anchor.y), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, top + h * 0.60f), Offset(cx + w * 0.28f, anchor.y), strokeWidth = stroke, cap = StrokeCap.Round)
}

@Composable
private fun RoutePlannerPickerDialog(
    savedRoutes: List<PlannedRoute>,
    selectedRoute: PlannedRoute?,
    onDismiss: () -> Unit,
    onSelectRoute: (PlannedRoute?) -> Unit,
    onCreateLoop: (name: String, distanceKm: Double) -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var customDistanceText by remember { mutableStateOf("5.0") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1C1E26))
                .border(1.dp, Color(0xFF2A2D38), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select or Plan Route", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Follow a planned route while KINETRA records your real GPS path, or choose Free Workout.",
                    color = TextGray,
                    fontSize = 11.sp
                )

                // No planned route option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedRoute == null) KinetraBurgundy.copy(alpha = 0.2f) else Color(0xFF242732))
                        .clickable { onSelectRoute(null) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Free Workout (No Planned Route)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (selectedRoute == null) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(modifier = Modifier.heightIn(max = 170.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedRoutes) { route ->
                        val isSel = selectedRoute?.id == route.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) KinetraBurgundy.copy(alpha = 0.2f) else Color(0xFF242732))
                                .clickable { onSelectRoute(route) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(route.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${route.activityType.displayName} · ${String.format(Locale.US, "%.1f km", route.totalDistanceMeters / 1000.0)}",
                                    color = TextGray,
                                    fontSize = 11.sp
                                )
                            }
                            if (isSel) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF2A2D38))
                Text("Quick Plan Custom Loop", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Route Name", fontSize = 11.sp) },
                        modifier = Modifier.weight(1.4f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customDistanceText,
                        onValueChange = { customDistanceText = it },
                        label = { Text("km", fontSize = 11.sp) },
                        modifier = Modifier.weight(0.7f),
                        singleLine = true
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Close") }
                    Button(
                        onClick = {
                            val dist = customDistanceText.toDoubleOrNull() ?: 5.0
                            onCreateLoop(customName, dist)
                        },
                        enabled = (customDistanceText.toDoubleOrNull() ?: 0.0) >= 0.4,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text("Plan Loop", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualIndoorOrSwimDialog(
    defaultActivity: ActivityType,
    onDismiss: () -> Unit,
    onSave: (ActivityType, Double, Int) -> Unit
) {
    var selectedType by remember { mutableStateOf(defaultActivity) }
    var distanceText by remember { mutableStateOf("2.0") }
    var minutesText by remember { mutableStateOf("20") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1C1E26))
                .border(1.dp, Color(0xFF2A2D38), RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Log Indoor / Swim Session", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "For treadmills, stationary bikes, and swimming pools where phone GPS cannot measure distance.",
                    color = TextGray,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ActivityType.INDOOR_WORKOUT, ActivityType.SWIMMING).forEach { act ->
                        val sel = selectedType == act
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) KinetraBurgundy else Color(0xFF242732))
                                .clickable { selectedType = act }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(act.displayName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = { Text("Distance (km)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it },
                        label = { Text("Minutes") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val d = distanceText.toDoubleOrNull() ?: 0.0
                            val m = minutesText.toIntOrNull() ?: 0
                            onSave(selectedType, d, m)
                        },
                        enabled = (distanceText.toDoubleOrNull() ?: 0.0) > 0 && (minutesText.toIntOrNull() ?: 0) > 0,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text("Save Log", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private val previewMetrics = LiveMetrics(
    durationSeconds = 1714,
    distanceMeters = 6240.0,
    currentSpeedKmh = 12.8f,
    averageSpeedKmh = 13.1f,
    averagePaceSecondsPerKm = 275f,
    calories = 468,
    heartRate = null
)

private val previewRoute = listOf(
    GpsPoint(51.5360, -0.0410),
    GpsPoint(51.5372, -0.0395),
    GpsPoint(51.5385, -0.0378),
    GpsPoint(51.5401, -0.0365)
)

@Preview(showBackground = true, backgroundColor = 0xFF0F1015, name = "Phone Tracking - Idle")
@Composable
private fun LiveTrackingIdlePreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        LiveTrackingContent(
            selectedActivity = ActivityType.RUNNING,
            trackingState = TrackingState.IDLE,
            metrics = LiveMetrics(),
            routePoints = emptyList(),
            isPhoneFallback = true,
            liveMotion = null,
            onBack = {},
            onDevicesClick = {},
            onSelectActivity = {},
            onStartClick = {},
            onPauseClick = {},
            onResumeClick = {},
            onFinishRequest = {},
            onResetClick = {},
            onDoneClick = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F1015, name = "Phone Tracking - Active")
@Composable
private fun LiveTrackingActivePreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        LiveTrackingContent(
            selectedActivity = ActivityType.RUNNING,
            trackingState = TrackingState.TRACKING,
            metrics = previewMetrics,
            routePoints = previewRoute,
            isPhoneFallback = true,
            liveMotion = null,
            onBack = {},
            onDevicesClick = {},
            onSelectActivity = {},
            onStartClick = {},
            onPauseClick = {},
            onResumeClick = {},
            onFinishRequest = {},
            onResetClick = {},
            onDoneClick = {}
        )
    }
}
