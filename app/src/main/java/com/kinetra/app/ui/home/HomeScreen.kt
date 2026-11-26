package com.kinetra.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartActivityClick: (com.kinetra.app.tracking.model.ActivityType) -> Unit = {},
    onStartRunClick: () -> Unit = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.RUNNING) },
    onRaceDetailsClick: () -> Unit,
    onAiIntelligenceClick: () -> Unit,
    onNotificationsClick: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    onMenuClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    HomeScreenContent(
        state = state,
        unreadNotificationsCount = unreadNotificationsCount,
        onStartActivityClick = onStartActivityClick,
        onStartRunClick = onStartRunClick,
        onRaceDetailsClick = onRaceDetailsClick,
        onAiIntelligenceClick = onAiIntelligenceClick,
        onNotificationsClick = onNotificationsClick,
        onMenuClick = onMenuClick
    )
}

@Composable
internal fun HomeScreenContent(
    state: HomeUiState,
    unreadNotificationsCount: Int,
    onStartActivityClick: (com.kinetra.app.tracking.model.ActivityType) -> Unit = {},
    onStartRunClick: () -> Unit,
    onRaceDetailsClick: () -> Unit,
    onAiIntelligenceClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark
    val workouts by com.kinetra.app.tracking.repository.WorkoutRepository.workouts.collectAsState()

    val totalDistanceKm = remember(workouts) {
        workouts.sumOf { it.distanceMeters } / 1000.0
    }
    val distanceDisplay = if (totalDistanceKm > 0.0) {
        String.format(java.util.Locale.US, "%.1f", totalDistanceKm)
    } else {
        "12.5"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F1015) else KinetraBlushWhite)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top App Bar: Hamburger left, Notification bell right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Menu",
                        tint = if (isDark) Color.White else KinetraTextBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onNotificationsClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = if (isDark) Color.White else KinetraTextBlack,
                        modifier = Modifier.size(22.dp)
                    )
                    if (unreadNotificationsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(KinetraBurgundy)
                        )
                    }
                }
            }

            // Screen 3 & 10 Mockup: Hello, Athlete! Header + Floating Athletic Sneaker Visual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, Athlete!",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Keep going, you're doing great!",
                        color = KinetraTextMuted,
                        fontSize = 13.sp
                    )
                }

                FloatingRunningShoeGraphic(
                    size = 72.dp,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            // Prominent Burgundy "Total Distance" Card (12.5 km or real athlete telemetry, ↑ 12%, Bar Chart)
            TotalDistanceCard(
                distanceKm = distanceDisplay,
                trendText = "↑ 12%"
            )

            // Quick Start Section (Walk, Run, Cycle)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Quick Start",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickStartCard(
                        title = "Walk",
                        icon = Icons.Filled.DirectionsWalk,
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.WALKING) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickStartCard(
                        title = "Run",
                        icon = Icons.Filled.DirectionsRun,
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.RUNNING) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickStartCard(
                        title = "Cycle",
                        icon = Icons.Filled.DirectionsBike,
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.CYCLING) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Upcoming Events Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Events",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "View All >",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onRaceDetailsClick() }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                UpcomingEventMiniCard(
                    title = state.nextRaceName.ifBlank { "City Marathon 2026" },
                    dateTime = state.nextRaceDate.ifBlank { "Dec 14, 2026 • 7:00 AM" },
                    venue = state.nextRaceLocation.ifBlank { "New Delhi" },
                    onRegisterClick = onRaceDetailsClick
                )
            }

            // Recent Session Telemetry Card
            KinetraCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LAST ACTIVITY · ${state.lastActivityDate}",
                        color = KinetraTextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = state.lastActivityTime,
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = state.lastActivityTitle,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private val sampleHomePreviewState = HomeUiState(
    athleteName = "Alex",
    dateString = "WED 18 NOV 2026",
    locationString = "LONDON, UK",
    nextRaceName = "RIVERSIDE 10K",
    nextRaceDate = "22 NOV 2026 · 09:00",
    nextRaceLocation = "Victoria Park, London",
    nextRaceFee = "£35",
    weeklyMileage = "28.5 km",
    personalBest = "46:12",
    pbAvgPace = "4:37 /km",
    lastActivityTitle = "Morning Tempo Run",
    lastActivityTime = "47:36",
    lastActivityDate = "YESTERDAY",
    aiRecommendation = "Your pacing stayed steady across splits 6–9 km. Add an easy 5 km recovery jog before race day."
)

@Preview(showBackground = true, name = "Home Dashboard - Light")
@Composable
private fun HomeScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        HomeScreenContent(
            state = sampleHomePreviewState,
            unreadNotificationsCount = 2,
            onStartRunClick = {},
            onRaceDetailsClick = {},
            onAiIntelligenceClick = {},
            onNotificationsClick = {},
            onMenuClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Home Dashboard - Dark")
@Composable
private fun HomeScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        HomeScreenContent(
            state = sampleHomePreviewState,
            unreadNotificationsCount = 2,
            onStartRunClick = {},
            onRaceDetailsClick = {},
            onAiIntelligenceClick = {},
            onNotificationsClick = {},
            onMenuClick = {}
        )
    }
}
