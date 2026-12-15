package com.kinetra.app.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.WorkoutSession
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WorkoutHistoryScreen(
    onBack: () -> Unit,
    onShareWorkoutClick: ((WorkoutSession) -> Unit)? = null
) {
    val workouts by WorkoutRepository.workouts.collectAsState()
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()) }
    var selectedSession by remember { mutableStateOf<WorkoutSession?>(null) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KinetraScreenHeader(
                title = "Workout History",
                subtitle = "KINETRA · LOGBOOK",
                onBack = onBack
            )

            if (workouts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(AccentTintSurface)
                                .border(1.dp, CardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = BrandAccentText,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Workouts Yet",
                            color = TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Start a live walk, run, cycle, or general workout to build your training log.",
                            color = TextGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = workouts,
                        key = { index, item -> "${item.id}_$index" }
                    ) { _, rawSession ->
                        val session = WorkoutRepository.sanitizeWorkoutSession(rawSession)
                        val formattedDate = runCatching {
                            if (session.startTimeMillis > 0L) dateFormat.format(Date(session.startTimeMillis)) else "Date unavailable"
                        }.getOrDefault("Date unavailable")

                        WorkoutCard(
                            session = session,
                            dateString = formattedDate,
                            onCardClick = { selectedSession = session },
                            onShareClick = onShareWorkoutClick?.let { cb -> { cb(session) } }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        selectedSession?.let { detail ->
            val detailDate = runCatching {
                if (detail.startTimeMillis > 0L) dateFormat.format(Date(detail.startTimeMillis)) else "Date unavailable"
            }.getOrDefault("Date unavailable")
            AlertDialog(
                onDismissRequest = { selectedSession = null },
                title = {
                    Text(
                        text = detail.activityType.displayName,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(detailDate, color = TextGray, fontSize = 12.sp)
                        Text(
                            text = if (detail.hasDistanceMetric && detail.distanceMeters > 0.0) {
                                "Distance: ${String.format(Locale.US, "%.2f km", detail.distanceMeters / 1000.0)}"
                            } else {
                                "Distance: --"
                            },
                            color = TextWhite,
                            fontSize = 13.sp
                        )
                        Text("Duration: ${formatDuration(detail.durationSeconds)}", color = TextWhite, fontSize = 13.sp)
                        Text("Average Pace: ${detail.averagePaceFormatted}", color = TextWhite, fontSize = 13.sp)
                        if (detail.caloriesBurned > 0) {
                            Text("Calories: ${detail.caloriesBurned} kcal", color = TextWhite, fontSize = 13.sp)
                        }
                        if (detail.averageHeartRate != null) {
                            Text("Average HR: ${detail.averageHeartRate} bpm", color = TextWhite, fontSize = 13.sp)
                        }
                        Text(
                            text = if (detail.routeCoordinates.isNotEmpty()) {
                                "GPS Route: ${detail.routeCoordinates.size} recorded waypoints"
                            } else {
                                "GPS Route: No GPS route recorded for this session"
                            },
                            color = TextGray,
                            fontSize = 12.sp
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedSession = null }) {
                        Text("Close", color = BrandAccentText, fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = CardBackground
            )
        }
    }
}

@Composable
private fun WorkoutCard(
    session: WorkoutSession,
    dateString: String,
    onCardClick: () -> Unit = {},
    onShareClick: (() -> Unit)? = null
) {
    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val icon = when (session.activityType) {
                    ActivityType.RUNNING -> Icons.Filled.DirectionsRun
                    ActivityType.CYCLING -> Icons.Filled.DirectionsBike
                    ActivityType.WALKING -> Icons.Filled.DirectionsWalk
                    ActivityType.GENERAL_WORKOUT, ActivityType.INDOOR_WORKOUT -> Icons.Filled.FitnessCenter
                    ActivityType.SWIMMING -> Icons.Filled.Pool
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentTintSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BrandAccentText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = session.activityType.displayName,
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$dateString · ${when (session.sourceType) {
                            "manual" -> "Manual Log"
                            "health_connect_import" -> "Health Connect (${session.healthConnectSourceLabel ?: "Smartwatch"})"
                            "wearable_import" -> session.wearableBrand.displayName
                            else -> if (session.enrichedFromHealthConnect) {
                                "Phone GPS + ${session.healthConnectSourceLabel ?: "Health Connect"}"
                            } else {
                                "Phone GPS"
                            }
                        }}",
                        color = TextGray,
                        fontSize = 11.sp
                    )
                    session.plannedRouteName?.let { routeName ->
                        Text(
                            text = "Route: $routeName",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (onShareClick != null && session.sourceType != "manual" && session.sourceType != "health_connect_import" && session.durationSeconds >= 30 && session.distanceMeters > 0) {
                TextButton(onClick = onShareClick, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Activity",
                        tint = BrandAccentText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", color = BrandAccentText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = CardBorderSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricColumn(
                "DISTANCE",
                if (session.hasDistanceMetric && session.distanceMeters > 0.0) {
                    String.format(Locale.US, "%.2f km", session.distanceMeters / 1000.0)
                } else {
                    "--"
                },
                BrandAccentText
            )
            MetricColumn("DURATION", formatDuration(session.durationSeconds), TextWhite)
            MetricColumn("PACE", session.averagePaceFormatted, TextWhite)
            if (session.caloriesBurned > 0) {
                MetricColumn("CALORIES", "${session.caloriesBurned} kcal", TextSecondary)
            }
            if (session.steps != null) {
                MetricColumn("STEPS", "${session.steps}", TextWhite)
            }
            if (session.averageHeartRate != null) {
                val hrText = if (session.maxHeartRate != null) {
                    "${session.averageHeartRate} (max ${session.maxHeartRate})"
                } else {
                    "${session.averageHeartRate} bpm"
                }
                MetricColumn("AVG HR", hrText, BrandAccentText)
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, color: Color) {
    Column {
        Text(text = label, color = TextGray, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatDuration(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%d:%02d", m, s)
}
