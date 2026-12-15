package com.kinetra.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*
import com.kinetra.app.wearable.healthconnect.HealthConnectManager
import com.kinetra.app.wearable.healthconnect.HealthConnectStatus
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncState

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartActivityClick: (com.kinetra.app.tracking.model.ActivityType) -> Unit = {},
    onStartRunClick: () -> Unit = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.RUNNING) },
    onRaceDetailsClick: () -> Unit,
    onAiIntelligenceClick: () -> Unit,
    onNotificationsClick: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    onMenuClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onRoutePlanningClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val hcStatus by viewModel.hcStatus.collectAsState()
    val hcSyncState by viewModel.hcSyncState.collectAsState()
    val dailyStepGoal by viewModel.dailyStepGoal.collectAsState()

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createRequestPermissionsContract()
    ) { granted ->
        viewModel.handleHealthConnectPermissionResult(context, granted)
    }

    LaunchedEffect(Unit) {
        viewModel.syncStepsIfNeeded(context)
    }

    HomeScreenContent(
        state = state,
        hcStatus = hcStatus,
        hcSyncState = hcSyncState,
        dailyStepGoal = dailyStepGoal,
        unreadNotificationsCount = unreadNotificationsCount,
        onRefreshSteps = { viewModel.refreshStepsNow(context) },
        onConnectHealthConnect = { hcPermissionLauncher.launch(HealthConnectManager.READ_PERMISSIONS) },
        onUpdateStepGoal = { viewModel.updateDailyStepGoal(it) },
        onStartActivityClick = onStartActivityClick,
        onStartRunClick = onStartRunClick,
        onRaceDetailsClick = onRaceDetailsClick,
        onAiIntelligenceClick = onAiIntelligenceClick,
        onNotificationsClick = onNotificationsClick,
        onMenuClick = onMenuClick,
        onCommunityClick = onCommunityClick,
        onRoutePlanningClick = onRoutePlanningClick
    )
}

@Composable
internal fun HomeScreenContent(
    state: HomeUiState,
    hcStatus: HealthConnectStatus? = null,
    hcSyncState: HealthConnectSyncState = HealthConnectSyncState(),
    dailyStepGoal: Int = DailyStepGoalManager.DEFAULT_DAILY_STEP_GOAL,
    unreadNotificationsCount: Int,
    onRefreshSteps: () -> Unit = {},
    onConnectHealthConnect: () -> Unit = {},
    onUpdateStepGoal: (Int) -> Unit = {},
    onStartActivityClick: (com.kinetra.app.tracking.model.ActivityType) -> Unit = {},
    onStartRunClick: () -> Unit,
    onRaceDetailsClick: () -> Unit,
    onAiIntelligenceClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMenuClick: () -> Unit,
    onCommunityClick: () -> Unit = {},
    onRoutePlanningClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark

    Box(
        modifier = Modifier.fillMaxSize()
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
                        text = "Hello ${state.athleteName} \uD83D\uDC4B",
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

            // Real Daily Steps & Sunday-Saturday Weekly Progress Card
            TotalStepsWeeklyCard(
                hcStatus = hcStatus,
                hcSyncState = hcSyncState,
                dailyStepGoal = dailyStepGoal,
                onRefreshSteps = onRefreshSteps,
                onConnectHealthConnect = onConnectHealthConnect,
                onUpdateGoal = onUpdateStepGoal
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
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.WALKING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedWalkingCharacter()
                    }
                    QuickStartCard(
                        title = "Run",
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.RUNNING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedRunningCharacter()
                    }
                    QuickStartCard(
                        title = "Cycle",
                        onClick = { onStartActivityClick(com.kinetra.app.tracking.model.ActivityType.CYCLING) },
                        modifier = Modifier.weight(1f)
                    ) {
                        AnimatedCyclingCharacter()
                    }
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

            // KINETRA Community Quick Card
            KinetraClickableCard(
                onClick = onCommunityClick,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KinetraBurgundy.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = "KINETRA Community",
                                tint = KinetraBurgundy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "KINETRA Community",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clubs · Leaderboards · Challenges",
                                color = KinetraTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KinetraBurgundy
                    )
                }
            }

            // Route Planning & Discovery Quick Card
            KinetraClickableCard(
                onClick = onRoutePlanningClick,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KinetraBurgundy.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = "Route Planning & Discovery",
                                tint = KinetraBurgundy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Route Planning & Discovery",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Map · Turn-by-Turn · Saved Routes",
                                color = KinetraTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = KinetraBurgundy
                    )
                }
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
        Box(modifier = Modifier.fillMaxSize()) {
            KinetraFlowingBackground()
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
}

@Preview(showBackground = true, name = "Home Dashboard - Dark")
@Composable
private fun HomeScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        Box(modifier = Modifier.fillMaxSize()) {
            KinetraFlowingBackground()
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
}
