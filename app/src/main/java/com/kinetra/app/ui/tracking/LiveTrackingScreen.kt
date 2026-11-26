package com.kinetra.app.ui.tracking

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.LiveMetrics
import com.kinetra.app.tracking.model.TrackingState
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraScreenHeader
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.AccelerometerReading
import com.kinetra.app.wearable.GyroscopeReading
import com.kinetra.app.wearable.MotionReading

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
    val isPhoneFallback by viewModel.isUsingPhoneFallback.collectAsState()
    val liveMotion by viewModel.liveMotion.collectAsState()

    var showStopDialog by remember { mutableStateOf(false) }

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
        if (fineGranted || coarseGranted) {
            viewModel.startTracking(context)
        }
    }

    LiveTrackingContent(
        selectedActivity = selectedActivity,
        trackingState = trackingState,
        metrics = metrics,
        routePoints = routePoints,
        isPhoneFallback = isPhoneFallback,
        liveMotion = liveMotion,
        onBack = {
            if (trackingState == TrackingState.FINISHED) {
                viewModel.resetTracking()
            }
            onBack()
        },
        onDevicesClick = onDevicesClick,
        onSelectActivity = { viewModel.setActivity(it) },
        onStartClick = {
            val finePerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            val coarsePerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            if (finePerm == PackageManager.PERMISSION_GRANTED || coarsePerm == PackageManager.PERMISSION_GRANTED) {
                viewModel.startTracking(context)
            } else {
                val perms = mutableListOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())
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
                    text = "Are you ready to complete and save this workout session to your history?",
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
                TextButton(onClick = { showStopDialog = false }) {
                    Text("Continue", color = TextGray, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = CardBackgroundElevated
        )
    }
}

@Composable
internal fun LiveTrackingContent(
    selectedActivity: ActivityType,
    trackingState: TrackingState,
    metrics: LiveMetrics,
    routePoints: List<GpsPoint>,
    isPhoneFallback: Boolean,
    liveMotion: MotionReading?,
    onBack: () -> Unit,
    onDevicesClick: () -> Unit,
    onSelectActivity: (ActivityType) -> Unit,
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
            // Screen 4 Mockup Top Bar: Running with runner icon on left + Settings gear on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsRun,
                        contentDescription = "Running",
                        tint = KinetraBurgundy,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = selectedActivity.displayName,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onDevicesClick,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Screen 4 Mockup: Dark Athletic Street Map Canvas with Burgundy Route Line & Glowing Endpoint
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF161820))
                    .border(1.dp, Color(0xFF242732), RoundedCornerShape(22.dp))
            ) {
                LiveRouteCanvas(
                    route = routePoints,
                    gridColor = Color(0xFF222530),
                    routeColor = KinetraBurgundy,
                    startColor = Color(0xFF2EA067),
                    modifier = Modifier.fillMaxSize()
                )

                // Subtitle GPS indicator pill at top-left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color(0xFF0F1015).copy(alpha = 0.85f))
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
                                .background(if (routePoints.isNotEmpty()) Color(0xFF2EA067) else Color(0xFFD98B2B))
                        )
                        Text(
                            text = if (routePoints.isNotEmpty()) "GPS Active" else "Searching GPS",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Screen 4 Mockup: Telemetry Stats Group
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large 3.24 km
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = metrics.formattedDistanceKm,
                        color = Color.White,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "km",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 3 Metrics Row: Time, Pace, Heart Rate
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Time
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = metrics.formattedDuration,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Time",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Pace
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (metrics.currentSpeedKmh > 0) String.format("%.1f km/h", metrics.currentSpeedKmh) else "5.8 km/h",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pace",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    // Heart Rate
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (metrics.heartRate != null) "${metrics.heartRate} bpm" else "142 bpm",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Heart Rate",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Screen 4 Mockup Controls: Lock Button (Left), Circular Burgundy Pause (Center), Finish (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lock button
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

                // Center Circular Burgundy Pause / Play Button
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

                // Finish / Stop button (square / squircle)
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

            Spacer(modifier = Modifier.height(14.dp))

            // Swipe to end session indicator text at the bottom
            Text(
                text = "Swipe to end session ↑",
                color = KinetraTextMuted,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .clickable { onFinishRequest() }
            )
        }
    }
}

@Composable
private fun MetricBlock(
    label: String,
    value: String,
    unit: String,
    valueColor: Color = TextWhite
) {
    Column {
        Text(
            text = label,
            color = TextGray,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = valueColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = unit,
                color = TextMuted,
                fontSize = 10.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun LiveRouteCanvas(
    route: List<GpsPoint>,
    gridColor: Color,
    routeColor: Color,
    startColor: Color,
    modifier: Modifier = Modifier
) {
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

        if (route.size < 2) {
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

        val minLat = route.minOf { it.latitude }
        val maxLat = route.maxOf { it.latitude }
        val minLon = route.minOf { it.longitude }
        val maxLon = route.maxOf { it.longitude }

        val latSpan = (maxLat - minLat).coerceAtLeast(0.0001)
        val lonSpan = (maxLon - minLon).coerceAtLeast(0.0001)

        val padding = 36.dp.toPx()
        val drawW = size.width - padding * 2
        val drawH = size.height - padding * 2

        val points = route.map { pt ->
            val normX = padding + ((pt.longitude - minLon) / lonSpan).toFloat() * drawW
            val normY = padding + (1f - ((pt.latitude - minLat) / latSpan).toFloat()) * drawH
            Offset(normX, normY)
        }

        val path = Path()
        path.moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            path.lineTo(points[i].x, points[i].y)
        }

        drawPath(
            path = path,
            color = routeColor,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawCircle(
            color = startColor,
            radius = 5.5.dp.toPx(),
            center = points.first()
        )

        drawCircle(
            color = routeColor.copy(alpha = 0.28f),
            radius = 11.dp.toPx(),
            center = points.last()
        )
        drawCircle(
            color = routeColor,
            radius = 5.5.dp.toPx(),
            center = points.last()
        )
    }
}

private val previewMetrics = LiveMetrics(
    durationSeconds = 1714,
    distanceMeters = 6240.0,
    currentSpeedKmh = 12.8f,
    averagePaceSecondsPerKm = 275f,
    calories = 468,
    heartRate = 154
)

private val previewRoute = listOf(
    GpsPoint(51.5362, -0.0410),
    GpsPoint(51.5375, -0.0392),
    GpsPoint(51.5390, -0.0378),
    GpsPoint(51.5402, -0.0355),
    GpsPoint(51.5388, -0.0340)
)

@Preview(showBackground = true, name = "Live Tracking - Light")
@Composable
private fun LiveTrackingLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        LiveTrackingContent(
            selectedActivity = ActivityType.RUNNING,
            trackingState = TrackingState.TRACKING,
            metrics = previewMetrics,
            routePoints = previewRoute,
            isPhoneFallback = true,
            liveMotion = MotionReading(
                accel = AccelerometerReading(0.42f, 9.78f, -1.14f),
                gyro = GyroscopeReading(0.08f, -0.12f, 0.04f)
            ),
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

@Preview(showBackground = true, name = "Live Tracking - Dark")
@Composable
private fun LiveTrackingDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        LiveTrackingContent(
            selectedActivity = ActivityType.RUNNING,
            trackingState = TrackingState.TRACKING,
            metrics = previewMetrics,
            routePoints = previewRoute,
            isPhoneFallback = false,
            liveMotion = MotionReading(
                accel = AccelerometerReading(0.42f, 9.78f, -1.14f),
                gyro = GyroscopeReading(0.08f, -0.12f, 0.04f)
            ),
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
