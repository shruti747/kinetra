package com.kinetra.app.ui.tracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.tracking.hydration.HydrationIntervalPresets
import com.kinetra.app.tracking.hydration.HydrationProgressStatus
import com.kinetra.app.tracking.hydration.HydrationReminderMode
import com.kinetra.app.tracking.hydration.HydrationSportPreference
import com.kinetra.app.tracking.hydration.HydrationTriggerEvent
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.ui.theme.AthleticAmber
import com.kinetra.app.ui.theme.KinetraBurgundy

@Composable
fun HydrationSetupCard(
    activityType: ActivityType,
    preference: HydrationSportPreference,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectMode: (HydrationReminderMode) -> Unit,
    onSelectTimeMinutes: (Int) -> Unit,
    onSelectDistanceKm: (Double) -> Unit
) {
    if (activityType !in listOf(ActivityType.WALKING, ActivityType.RUNNING, ActivityType.CYCLING)) {
        return
    }

    var expanded by remember(activityType) { mutableStateOf(false) }
    var showCustomTime by remember(activityType) {
        mutableStateOf(preference.timeIntervalMinutes !in HydrationIntervalPresets.TIME_MINUTES)
    }
    var customTimeInput by remember(activityType, preference.timeIntervalMinutes) {
        mutableStateOf(preference.timeIntervalMinutes.toString())
    }
    var customTimeError by remember { mutableStateOf<String?>(null) }

    var showCustomDist by remember(activityType) {
        mutableStateOf(preference.distanceIntervalKm !in HydrationIntervalPresets.DISTANCE_KM)
    }
    var customDistInput by remember(activityType, preference.distanceIntervalKm) {
        mutableStateOf(HydrationSportPreference.formatKm(preference.distanceIntervalKm))
    }
    var customDistError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF171922))
            .border(1.dp, Color(0xFF282B36), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = if (preference.enabled) KinetraBurgundy else Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
                Column {
                    Text(
                        text = "Hydration Reminders",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${activityType.displayName} • ${preference.summaryLabel()}",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Switch(
                    checked = preference.enabled,
                    onCheckedChange = { enabled ->
                        onToggleEnabled(enabled)
                        if (enabled) expanded = true
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = KinetraBurgundy,
                        uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                        uncheckedTrackColor = Color(0xFF2A2D38)
                    )
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded && preference.enabled) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasNotificationPermission) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF281A10))
                            .border(1.dp, AthleticAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = AthleticAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Notification permission denied — hydration alerts may not be delivered.",
                                color = AthleticAmber,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Allow",
                            color = Color(0xFFFFD54F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onRequestNotificationPermission() }
                        )
                    }
                }

                // Mode selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HydrationReminderMode.entries.forEach { mode ->
                        val selected = preference.mode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (selected) KinetraBurgundy else Color(0xFF1E212B))
                                .border(
                                    1.dp,
                                    if (selected) KinetraBurgundy else Color(0xFF2A2D38),
                                    RoundedCornerShape(50.dp)
                                )
                                .clickable { onSelectMode(mode) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Time interval selector
                if (preference.mode == HydrationReminderMode.TIME || preference.mode == HydrationReminderMode.BOTH) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Time Interval",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HydrationIntervalPresets.TIME_MINUTES.forEach { mins ->
                                val isSel = !showCustomTime && preference.timeIntervalMinutes == mins
                                HydrationPresetChip(
                                    label = "${mins}m",
                                    selected = isSel,
                                    onClick = {
                                        showCustomTime = false
                                        customTimeError = null
                                        onSelectTimeMinutes(mins)
                                    }
                                )
                            }
                            HydrationPresetChip(
                                label = if (showCustomTime) "Custom (${preference.timeIntervalMinutes}m)" else "Custom",
                                selected = showCustomTime,
                                onClick = { showCustomTime = true }
                            )
                        }
                        if (showCustomTime) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = customTimeInput,
                                    onValueChange = { raw ->
                                        customTimeInput = raw.filter { it.isDigit() }.take(3)
                                        val parsed = customTimeInput.toIntOrNull()
                                        val valid = parsed?.let { HydrationIntervalPresets.validateTimeMinutes(it) }
                                        if (valid != null) {
                                            customTimeError = null
                                            onSelectTimeMinutes(valid)
                                        } else {
                                            customTimeError = "Enter 1–180 min"
                                        }
                                    },
                                    label = { Text("Minutes (1–180)", fontSize = 10.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp)
                                )
                                customTimeError?.let { err ->
                                    Text(err, color = AthleticAmber, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }

                // Distance interval selector
                if (preference.mode == HydrationReminderMode.DISTANCE || preference.mode == HydrationReminderMode.BOTH) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Distance Interval",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HydrationIntervalPresets.DISTANCE_KM.forEach { km ->
                                val isSel = !showCustomDist && preference.distanceIntervalKm == km
                                HydrationPresetChip(
                                    label = "${HydrationSportPreference.formatKm(km)} km",
                                    selected = isSel,
                                    onClick = {
                                        showCustomDist = false
                                        customDistError = null
                                        onSelectDistanceKm(km)
                                    }
                                )
                            }
                            HydrationPresetChip(
                                label = if (showCustomDist) "Custom (${HydrationSportPreference.formatKm(preference.distanceIntervalKm)} km)" else "Custom",
                                selected = showCustomDist,
                                onClick = { showCustomDist = true }
                            )
                        }
                        if (showCustomDist) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = customDistInput,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter { it.isDigit() || it == '.' }.take(5)
                                        customDistInput = cleaned
                                        val parsed = cleaned.toDoubleOrNull()
                                        val valid = parsed?.let { HydrationIntervalPresets.validateDistanceKm(it) }
                                        if (valid != null) {
                                            customDistError = null
                                            onSelectDistanceKm(valid)
                                        } else {
                                            customDistError = "Enter 0.2–100 km"
                                        }
                                    },
                                    label = { Text("Distance km (0.2–100)", fontSize = 10.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp)
                                )
                                customDistError?.let { err ->
                                    Text(err, color = AthleticAmber, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HydrationPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(if (selected) KinetraBurgundy.copy(alpha = 0.85f) else Color(0xFF1E212B))
            .border(
                1.dp,
                if (selected) KinetraBurgundy else Color(0xFF2A2D38),
                RoundedCornerShape(50.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun HydrationActiveStatusPill(
    status: HydrationProgressStatus,
    notificationBlocked: Boolean
) {
    val nextText = status.formatNextReminderText() ?: return
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(Color(0xFF1A1D27))
                .border(1.dp, KinetraBurgundy.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = KinetraBurgundy,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "Next drink reminder: $nextText",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (notificationBlocked) {
            Text(
                text = "System notifications disabled — background alerts may not appear",
                color = AthleticAmber,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun HydrationActivePromptBanner(
    event: HydrationTriggerEvent,
    onGotIt: () -> Unit,
    onSnooze: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF241018))
            .border(1.dp, KinetraBurgundy, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = Color(0xFFFF8FA3),
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = event.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = event.message,
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Snooze 5m",
                color = Color(0xFFFFD54F),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSnooze() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Text(
                text = "Got it",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(KinetraBurgundy)
                    .clickable { onGotIt() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
