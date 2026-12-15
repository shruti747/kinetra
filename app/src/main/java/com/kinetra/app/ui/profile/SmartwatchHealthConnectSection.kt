package com.kinetra.app.ui.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.healthconnect.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SmartwatchHealthConnectSection(
    isDark: Boolean
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val hcStatus by HealthConnectRepository.status.collectAsState()
    val syncState by HealthConnectRepository.syncState.collectAsState()
    var showHelpInfo by remember { mutableStateOf(false) }

    val permissionLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = HealthConnectManager.createRequestPermissionsContract()
        ) { granted ->
            coroutineScope.launch {
                HealthConnectRepository.handlePermissionResult(context, granted)
            }
        }
    } else {
        null
    }

    // Refresh availability & granted read permissions whenever user enters or returns to Settings
    if (!isPreview) {
        LaunchedEffect(Unit) {
            HealthConnectRepository.refreshStatus(context)
        }
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    coroutineScope.launch {
                        HealthConnectRepository.refreshStatus(context)
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val availability = hcStatus?.availabilityState ?: HealthConnectAvailabilityState.UNAVAILABLE
    val isAvailable = hcStatus?.isAvailable == true
    val hasAllPerms = hcStatus?.hasAllPermissions == true
    val grantedCount = hcStatus?.grantedPermissions?.size ?: 0
    val totalPerms = HealthConnectManager.REQUIRED_PERMISSIONS.size

    val cardBg = if (isDark) Color(0xFF1C1E26) else Color.White
    val cardBorder = if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey
    val subCardBg = if (isDark) Color(0xFF14161D) else Color(0xFFFFF8FA)
    val primaryText = if (isDark) Color.White else KinetraTextBlack

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Connected Health Data · Health Connect",
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (showHelpInfo) "Hide Guide" else "Setup Guide",
                color = KinetraBurgundy,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { showHelpInfo = !showHelpInfo }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header Row: Fastrack Volt S1 via Health Connect + Availability Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(KinetraBurgundy.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Watch,
                                contentDescription = null,
                                tint = KinetraBurgundy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Fastrack Volt S1 & Wearables",
                                color = primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Model FT38136 · Sync via Health Connect",
                                color = KinetraTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    val (availLabel, availColor) = when (availability) {
                        HealthConnectAvailabilityState.AVAILABLE -> "AVAILABLE" to AthleticGreen
                        HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED -> "UPDATE" to AthleticAmber
                        HealthConnectAvailabilityState.UNAVAILABLE -> "UNAVAILABLE" to KinetraTextMuted
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(availColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = availLabel,
                            color = availColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Availability + Permission Status Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(subCardBg)
                        .border(1.dp, cardBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusLineRow(
                        label = "Health Connect",
                        value = when (availability) {
                            HealthConnectAvailabilityState.AVAILABLE -> "Available on Android device"
                            HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED -> "Provider update required"
                            HealthConnectAvailabilityState.UNAVAILABLE -> "Unavailable on this Android version"
                        },
                        valueColor = if (isAvailable) AthleticGreen else KinetraTextMuted,
                        isDark = isDark
                    )

                    StatusLineRow(
                        label = "Permission Status",
                        value = when {
                            !isAvailable -> "Unavailable"
                            hasAllPerms -> "Health Connect access granted"
                            grantedCount > 0 -> "Partial access ($grantedCount/$totalPerms read permissions)"
                            else -> "Permissions not granted"
                        },
                        valueColor = when {
                            hasAllPerms -> AthleticGreen
                            grantedCount > 0 -> AthleticAmber
                            else -> KinetraBurgundy
                        },
                        isDark = isDark
                    )

                    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()) }
                    StatusLineRow(
                        label = "Last Sync",
                        value = syncState.lastSyncedAtMillis?.let { dateFormat.format(Date(it)) } ?: "Never synced",
                        valueColor = primaryText,
                        isDark = isDark
                    )
                }

                // Action Buttons: Connect Health Connect + Sync Now
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (availability == HealthConnectAvailabilityState.AVAILABLE) {
                                if (hasAllPerms) {
                                    // Open system Health Connect permissions screen when already granted
                                    runCatching {
                                        val intent = HealthConnectManager.createSettingsIntent(context)
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                } else {
                                    permissionLauncher?.launch(HealthConnectManager.READ_PERMISSIONS)
                                }
                            } else {
                                runCatching {
                                    val intent = HealthConnectManager.createSettingsIntent(context)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasAllPerms) {
                                if (isDark) Color(0xFF242732) else Color(0xFFF6EAEE)
                            } else {
                                KinetraBurgundy
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAllPerms) Icons.Filled.VerifiedUser else Icons.Filled.HealthAndSafety,
                            contentDescription = null,
                            tint = if (hasAllPerms) KinetraBurgundy else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                availability == HealthConnectAvailabilityState.PROVIDER_UPDATE_REQUIRED -> "Update Health Connect"
                                hasAllPerms -> "Manage Permissions"
                                else -> "Connect Health Connect"
                            },
                            color = if (hasAllPerms) primaryText else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                HealthConnectRepository.syncNow(context)
                            }
                        },
                        enabled = !syncState.isSyncing && isAvailable,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KinetraBurgundy,
                            disabledContainerColor = KinetraBurgundy.copy(alpha = 0.4f)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        if (syncState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refreshing…", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refresh Data", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Sync feedback banner (never assumes permissions mean synced watch data exists)
                val feedbackMsg = syncState.lastSyncMessage ?: hcStatus?.statusMessage
                if (!feedbackMsg.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (syncState.lastSyncHadError) AthleticAmber.copy(alpha = 0.12f)
                                else KinetraBurgundy.copy(alpha = 0.08f)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = feedbackMsg,
                            color = if (syncState.lastSyncHadError) AthleticAmber else KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Detected Fitness Data Sources (Fastrack Smart, Google Fit, etc.)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Detected Fitness Data Sources",
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (syncState.detectedSources.isEmpty()) {
                        Text(
                            text = "No Health Connect records scanned yet. Tap Sync Now after syncing your watch in Fastrack Smart World or Google Fit.",
                            color = KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    } else {
                        syncState.detectedSources.forEach { source ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(subCardBg)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (source.hasImportedRecords) AthleticGreen else AthleticAmber)
                                    )
                                    Column {
                                        Text(
                                            text = source.displayName,
                                            color = primaryText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = source.packageName,
                                            color = KinetraTextMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = if (source.hasImportedRecords) "${source.recordCount} records" else "Installed",
                                    color = if (source.hasImportedRecords) AthleticGreen else KinetraTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Connected Health Data Snapshot: Steps Today & Latest Recorded Heart Rate (never mocked)
                    val hrTimeFormat = remember { SimpleDateFormat("MMM dd · hh:mm a", Locale.getDefault()) }
                    val hasAnySnapshot = syncState.todayStepsTotal != null ||
                        syncState.latestHeartRateBpm != null ||
                        syncState.lastSyncedAtMillis != null

                    if (hasAnySnapshot) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val stepsValue = syncState.todayStepsTotal?.let {
                                String.format(Locale.US, "%,d", it)
                            } ?: "--"
                            val stepsSub = when {
                                syncState.todayStepsTotal == null -> "Steps permission needed"
                                syncState.todayStepsTotal == 0L -> "No steps recorded today"
                                !syncState.todayStepsSource.isNullOrBlank() -> "Source: ${syncState.todayStepsSource}"
                                else -> "Health Connect aggregated"
                            }
                            MetricChipBox(
                                label = "STEPS TODAY",
                                value = stepsValue,
                                sub = stepsSub,
                                bg = subCardBg,
                                border = cardBorder,
                                primaryText = primaryText,
                                modifier = Modifier.weight(1f)
                            )

                            val hrValue = syncState.latestHeartRateBpm?.let { "$it bpm" } ?: "--"
                            val hrSub = if (syncState.latestHeartRateBpm != null) {
                                buildString {
                                    append(syncState.latestHeartRateSource ?: "Health Connect")
                                    syncState.latestHeartRateTimeMillis?.let { ts ->
                                        append(" · ")
                                        append(hrTimeFormat.format(Date(ts)))
                                    }
                                }
                            } else {
                                "No recorded HR found"
                            }
                            MetricChipBox(
                                label = "LATEST RECORDED HR (NOT LIVE)",
                                value = hrValue,
                                sub = hrSub,
                                bg = subCardBg,
                                border = cardBorder,
                                primaryText = primaryText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = "No Health Connect measurements loaded yet. Grant read access and tap Refresh Data to read today's steps and your latest recorded heart rate.",
                            color = KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Imported Smartwatch Workout History Preview
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Imported Workout History (${syncState.importedWorkouts.size})",
                        color = primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (syncState.importedWorkouts.isEmpty()) {
                        Text(
                            text = "No Health Connect workouts imported yet. Recorded sessions from Fastrack Smart or Google Fit will appear here and in Workout History without duplicating Phone GPS sessions.",
                            color = KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    } else {
                        val fmt = remember { SimpleDateFormat("MMM dd · hh:mm a", Locale.getDefault()) }
                        syncState.importedWorkouts.take(5).forEach { w ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(subCardBg)
                                    .border(1.dp, cardBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = w.title,
                                        color = primaryText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = w.sourceDisplayName,
                                        color = KinetraBurgundy,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append(fmt.format(Date(w.startTimeMillis)))
                                        append(" · ")
                                        append(formatMinutesSeconds(w.durationSeconds))
                                        w.distanceMeters?.takeIf { it > 0.0 }?.let {
                                            append(String.format(Locale.US, " · %.2f km", it / 1000.0))
                                        }
                                        w.averageHeartRate?.let { append(" · Avg $it bpm") }
                                        w.maxHeartRate?.let { append(" (Max $it)") }
                                        w.caloriesBurned?.let { append(" · $it kcal") }
                                        w.steps?.let { append(" · $it steps") }
                                    },
                                    color = KinetraTextMuted,
                                    fontSize = 11.sp
                                )
                                if (w.enrichedExistingSessionId != null) {
                                    Text(
                                        text = "Merged watch metrics into matching Phone GPS workout (duplicate prevented)",
                                        color = AthleticGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Connection & Architecture Help Info
                AnimatedVisibility(visible = showHelpInfo) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(subCardBg)
                            .border(1.dp, KinetraBurgundy.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "How Fastrack Volt S1 Sync Works",
                            color = KinetraBurgundy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. Sync your Fastrack Volt S1 (FT38136) inside the Fastrack Smart World app.\n" +
                                "2. Confirm Health Connect read access is enabled for Fastrack Smart, Google Fit, and KINETRA.\n" +
                                "3. During workouts, KINETRA uses Phone GPS for live route, distance, duration, and pace.\n" +
                                "4. Tap Sync Now after a workout to import watch heart rate, steps, calories, speed, and completed sessions locally on your phone (never uploaded automatically).",
                            color = KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLineRow(
    label: String,
    value: String,
    valueColor: Color,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = KinetraTextMuted,
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MetricChipBox(
    label: String,
    value: String,
    sub: String,
    bg: Color,
    border: Color,
    primaryText: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = KinetraTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = KinetraBurgundy, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = primaryText.copy(alpha = 0.7f), fontSize = 10.sp)
    }
}

private fun formatMinutesSeconds(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.US, "%dh %02dm", h, m) else String.format(Locale.US, "%d:%02d", m, s)
}
