package com.kinetra.app.ui.home

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.healthconnect.DailyStepSummary
import com.kinetra.app.wearable.healthconnect.HealthConnectStatus
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncEngine
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncState
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TotalStepsWeeklyCard(
    hcStatus: HealthConnectStatus?,
    hcSyncState: HealthConnectSyncState,
    dailyStepGoal: Int,
    onRefreshSteps: () -> Unit,
    onConnectHealthConnect: () -> Unit,
    onUpdateGoal: (Int) -> Unit
) {
    val context = LocalContext.current
    val isDark = KinetraTheme.colors.isDark
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val reduceMotion = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    var showGoalDialog by remember { mutableStateOf(false) }

    val isAvailable = hcStatus?.isAvailable == true
    val hasStepsPerm = hcStatus?.grantedPermissions?.any { it.endsWith("READ_STEPS") } == true
    val progress = remember(hcSyncState.todayStepsTotal, dailyStepGoal) {
        HealthConnectSyncEngine.computeStepGoalProgress(hcSyncState.todayStepsTotal, dailyStepGoal)
    }

    val lastSyncedLabel = remember(hcSyncState.lastSyncedAtMillis, hcSyncState.isSyncing) {
        when {
            hcSyncState.isSyncing -> "Syncing..."
            hcSyncState.lastSyncedAtMillis != null -> {
                val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
                "Updated ${fmt.format(Date(hcSyncState.lastSyncedAtMillis))}"
            }
            else -> "Not synced yet"
        }
    }

    KinetraCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp)
    ) {
        // Header row: Title + Synced timestamp + Refresh + Edit Goal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(KinetraBurgundy.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = KinetraBurgundy,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "TOTAL STEPS",
                        color = BrandAccentText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = lastSyncedLabel,
                        color = KinetraTextMuted,
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(if (isDark) Color(0xFF1D1F29) else Color(0xFFF5EEF0))
                        .clickable { showGoalDialog = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit Daily Step Goal",
                        tint = BrandAccentText,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Goal",
                        color = BrandAccentText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onRefreshSteps,
                    enabled = !hcSyncState.isSyncing,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh Steps",
                        tint = if (hcSyncState.isSyncing) KinetraTextMuted else BrandAccentText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            !isAvailable -> {
                Text(
                    text = hcStatus?.statusMessage ?: "Health Connect is unavailable on this device.",
                    color = KinetraTextMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
            !hasStepsPerm -> {
                Text(
                    text = "Connect Health Connect to display your real daily steps and weekly activity progress.",
                    color = if (isDark) Color(0xFFD5D7E0) else KinetraTextCharcoal,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onConnectHealthConnect,
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Connect Health Connect", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            else -> {
                val stepsToday = hcSyncState.todayStepsTotal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (stepsToday != null) numberFmt.format(stepsToday) else "--",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "steps",
                            color = KinetraTextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Text(
                        text = "${progress.percentage}% completed",
                        color = BrandAccentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (stepsToday != null) progress.fraction else 0f,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 500),
                    label = "daily_step_goal_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50.dp)),
                    color = KinetraBurgundy,
                    trackColor = if (isDark) Color(0xFF252834) else Color(0xFFEDE4E7)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily goal: ${numberFmt.format(dailyStepGoal)} steps",
                        color = KinetraTextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            stepsToday == null -> "Waiting for Health Connect sync"
                            stepsToday == 0L -> "No steps recorded yet today"
                            progress.isGoalReached -> "Daily goal reached!"
                            else -> "${numberFmt.format(progress.remainingSteps)} steps remaining"
                        },
                        color = if (progress.isGoalReached) AthleticGreen else KinetraTextMuted,
                        fontSize = 11.sp,
                        fontWeight = if (progress.isGoalReached) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth()
                    )
                }

                hcSyncState.todayStepsSource?.let { src ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Source: $src",
                        color = KinetraTextMuted,
                        fontSize = 10.sp
                    )
                }

                // Weekly Sunday -> Saturday Bar Chart
                val weekDays = remember(hcSyncState.weeklySteps) {
                    if (hcSyncState.weeklySteps.size == 7) {
                        hcSyncState.weeklySteps
                    } else {
                        HealthConnectSyncEngine.resolveSundayToSaturdayWeekWindows(
                            java.time.Instant.now(),
                            java.time.ZoneId.systemDefault()
                        ).map {
                            DailyStepSummary(
                                dayInitial = it.dayInitial,
                                dayName = it.dayName,
                                dateIso = it.dateIso,
                                steps = if (it.isToday) stepsToday else null,
                                isToday = it.isToday,
                                isFuture = it.isFuture
                            )
                        }
                    }
                }

                var selectedDateIso by remember {
                    mutableStateOf(HealthConnectSyncEngine.defaultSelectedDayIso(weekDays))
                }
                LaunchedEffect(weekDays) {
                    if (selectedDateIso == null || weekDays.none { it.dateIso == selectedDateIso }) {
                        selectedDateIso = HealthConnectSyncEngine.defaultSelectedDayIso(weekDays)
                    }
                }
                val selectedDay = weekDays.firstOrNull { it.dateIso == selectedDateIso } ?: weekDays.firstOrNull()

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = CardBorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Progress (Sun – Sat)",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap a day",
                        color = KinetraTextMuted,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                WeeklyStepsBarChart(
                    days = weekDays,
                    selectedDateIso = selectedDay?.dateIso,
                    dailyGoal = dailyStepGoal,
                    isDark = isDark,
                    reduceMotion = reduceMotion,
                    onSelectDay = { tapped -> selectedDateIso = tapped.dateIso }
                )

                if (selectedDay != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SelectedDayDetailBanner(
                        day = selectedDay,
                        dailyGoal = dailyStepGoal,
                        isDark = isDark,
                        reduceMotion = reduceMotion
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        DailyStepGoalDialog(
            currentGoal = dailyStepGoal,
            onDismiss = { showGoalDialog = false },
            onSave = { newGoal ->
                onUpdateGoal(newGoal)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun SelectedDayDetailBanner(
    day: DailyStepSummary,
    dailyGoal: Int,
    isDark: Boolean,
    reduceMotion: Boolean
) {
    AnimatedContent(
        targetState = day,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            }
        },
        label = "selected_day_step_detail"
    ) { currentDay ->
        val detail = remember(currentDay, dailyGoal) {
            HealthConnectSyncEngine.buildSelectedDayStepDetail(currentDay, dailyGoal)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF1A1C24) else Color(0xFFFBF5F7))
                .border(1.dp, KinetraBurgundy.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isNarrow = maxWidth < 250.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = detail.fullDayAndDate,
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    if (currentDay.isToday) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 50.dp)
                                .wrapContentWidth()
                                .clip(RoundedCornerShape(50.dp))
                                .background(KinetraBurgundy)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TODAY",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (isNarrow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = detail.stepsText,
                            color = if (detail.hasRecordedSteps) BrandAccentText else KinetraTextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2
                        )
                        Text(
                            text = detail.goalPercentageText,
                            color = if (detail.percentage >= 100) AthleticGreen else KinetraTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = detail.stepsText,
                            color = if (detail.hasRecordedSteps) BrandAccentText else KinetraTextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = detail.goalPercentageText,
                            color = if (detail.percentage >= 100) AthleticGreen else KinetraTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyStepsBarChart(
    days: List<DailyStepSummary>,
    selectedDateIso: String?,
    dailyGoal: Int,
    isDark: Boolean,
    reduceMotion: Boolean,
    onSelectDay: (DailyStepSummary) -> Unit
) {
    val maxScale = remember(days, dailyGoal) {
        val maxRecorded = days.mapNotNull { it.steps }.maxOrNull() ?: 0L
        maxOf(dailyGoal.toLong(), maxRecorded, 1L).toFloat()
    }
    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(days) {
        chartVisible = true
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            val isSelected = day.dateIso == selectedDateIso
            val steps = day.steps
            val targetFraction = when {
                !chartVisible || day.isFuture || steps == null || steps <= 0L -> 0.05f
                else -> (steps.toFloat() / maxScale).coerceIn(0.08f, 1f)
            }

            val animatedHeightFraction by androidx.compose.animation.core.animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550),
                label = "bar_height_${day.dateIso}"
            )

            val tier = HealthConnectSyncEngine.resolveMaroonIntensityLevel(steps, dailyGoal)
            val baseColor = when (tier) {
                4 -> Color(0xFF85002B) // Deep burgundy (highest)
                3 -> Color(0xFFA61C42) // Medium maroon
                2 -> Color(0xFFC9607A) // Medium-light maroon
                1 -> Color(0xFFE6A8B6) // Very light maroon
                else -> if (isDark) Color(0xFF262936) else Color(0xFFECE4E7)
            }
            // Brighter/lighter maroon highlight when selected
            val targetColor = if (isSelected) {
                Color(0xFFE05275)
            } else {
                baseColor
            }

            val animatedBarColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280),
                label = "bar_color_${day.dateIso}"
            )

            val animatedBarWidth by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 20.dp,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
                label = "bar_width_${day.dateIso}"
            )

            val compactStepLabel = when {
                day.isFuture || steps == null -> "--"
                steps >= 1000L -> String.format(Locale.US, "%.1fk", steps / 1000.0)
                else -> steps.toString()
            }

            val a11yDesc = when {
                day.isFuture -> "${day.dayName}: upcoming, tap for details"
                steps == null -> "${day.dayName}: 0 steps recorded, tap for details"
                else -> "${day.dayName}: $steps steps, tap for details"
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectDay(day) }
                    )
                    .semantics {
                        role = Role.Button
                        selected = isSelected
                        contentDescription = a11yDesc
                    }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = compactStepLabel,
                    color = if (isSelected || day.isToday) BrandAccentText else KinetraTextMuted,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(animatedBarWidth)
                        .weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedHeightFraction)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(animatedBarColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        1.5.dp,
                                        if (isDark) Color.White else KinetraBurgundy,
                                        RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                                    )
                                } else Modifier
                            )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isSelected -> Color(0xFFE05275)
                                day.isToday -> KinetraBurgundy
                                else -> Color.Transparent
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.dayInitial,
                        color = if (isSelected || day.isToday) Color.White else (if (isDark) Color(0xFFB5B8C4) else KinetraTextCharcoal),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected || day.isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyStepGoalDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var input by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
    val parsed = input.toIntOrNull()
    val isValid = parsed != null && DailyStepGoalManager.validateGoal(parsed) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Step Goal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set your personal daily step target (default: 5,000 steps).",
                    fontSize = 12.sp,
                    color = KinetraTextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyStepGoalManager.PRESET_GOALS.forEach { preset ->
                        val selected = parsed == preset
                        FilterChip(
                            selected = selected,
                            onClick = { input = preset.toString() },
                            label = { Text("${preset / 1000}k", fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw -> input = raw.filter { it.isDigit() }.take(6) },
                    label = { Text("Steps per day (1,000 – 100,000)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = !isValid
                )
                if (!isValid) {
                    Text(
                        text = "Enter a goal between 1,000 and 100,000 steps.",
                        color = AthleticRed,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onSave) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
            ) {
                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
