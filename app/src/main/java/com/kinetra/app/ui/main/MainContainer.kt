package com.kinetra.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.data.AuthSessionState
import com.kinetra.app.data.SessionManager
import com.kinetra.app.community.ui.*
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.tracking.route.RouteRepository
import com.kinetra.app.wearable.healthconnect.HealthConnectRepository
import com.kinetra.app.ui.ai.AiIntelligenceScreen
import com.kinetra.app.ui.ai.AiIntelligenceViewModel
import com.kinetra.app.ui.auth.*
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.devices.ConnectedDevicesScreen
import com.kinetra.app.ui.devices.ConnectedDevicesViewModel
import com.kinetra.app.ui.discover.DiscoverScreen
import com.kinetra.app.ui.discover.DiscoverViewModel
import com.kinetra.app.ui.drawer.*
import com.kinetra.app.ui.home.HomeScreen
import com.kinetra.app.ui.home.HomeViewModel
import com.kinetra.app.ui.profile.*
import com.kinetra.app.ui.race.*
import com.kinetra.app.ui.routes.RouteDetailsScreen
import com.kinetra.app.ui.routes.RoutePlannerViewModel
import com.kinetra.app.ui.routes.RoutePlanningScreen
import com.kinetra.app.ui.theme.*
import com.kinetra.app.ui.track.TrackScreen
import com.kinetra.app.ui.track.TrackViewModel
import com.kinetra.app.ui.tracking.LiveTrackingScreen
import com.kinetra.app.ui.tracking.LiveTrackingViewModel
import kotlinx.coroutines.launch

sealed class Screen {
    object Welcome : Screen()
    object SignIn : Screen()
    object SignUp : Screen()
    object PasswordRecovery : Screen()
    object MainContent : Screen()
    object RaceDay : Screen()
    object RaceEntry : Screen()
    object RaceConfirmed : Screen()
    object AiIntelligence : Screen()
    object RaceLog : Screen()
    object Notifications : Screen()
    object EditProfile : Screen()
    object Settings : Screen()
    object OrganizerDashboard : Screen()
    object LiveTracking : Screen()
    object RoutePlanning : Screen()
    object RouteDetails : Screen()
    object ConnectedDevices : Screen()
    object WorkoutHistory : Screen()
    object MyGoals : Screen()
    object Challenges : Screen()
    object Achievements : Screen()
    object HelpSupport : Screen()
    object Community : Screen()
    data class ClubDetails(val clubId: Int) : Screen()
    object ActivityDetails : Screen()
    data class ChallengeDetails(val challengeId: Int) : Screen()
}

private fun Screen.isAuthScreen(): Boolean =
    this is Screen.Welcome || this is Screen.SignIn || this is Screen.SignUp || this is Screen.PasswordRecovery

enum class BottomTab(val title: String) {
    HOME("Home"),
    HISTORY("History"),
    GOALS("Goals"),
    EVENTS("Events"),
    PROFILE("Profile")
}

data class NavDestination(
    val screen: Screen,
    val tab: BottomTab = BottomTab.HOME
)

@Composable
fun MainContainer(
    initialOpenEventId: Int? = null,
    initialNotificationId: Int? = null,
    initialOpenLiveTracking: Boolean = false
) {
    val context = LocalContext.current
    val authState by SessionManager.authState.collectAsState()

    // Initialize navigation root strictly from device authentication state (never default to Home unauthenticated)
    val backStack = remember {
        mutableStateListOf(
            if (SessionManager.authState.value is AuthSessionState.Authenticated) {
                NavDestination(Screen.MainContent, BottomTab.HOME)
            } else {
                NavDestination(Screen.Welcome)
            }
        )
    }

    val currentDestination = backStack.lastOrNull() ?: if (authState is AuthSessionState.Authenticated) {
        NavDestination(Screen.MainContent, BottomTab.HOME)
    } else {
        NavDestination(Screen.Welcome)
    }
    val currentScreen = currentDestination.screen
    val selectedTab = currentDestination.tab

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val authViewModel = remember { AuthViewModel() }
    val homeViewModel = remember { HomeViewModel() }
    val discoverViewModel = remember { DiscoverViewModel() }
    val trackViewModel = remember { TrackViewModel() }
    val profileViewModel = remember { ProfileViewModel() }
    val notificationsViewModel = remember { NotificationsViewModel() }
    val raceViewModel = remember { RaceViewModel() }
    val aiViewModel = remember { AiIntelligenceViewModel() }
    val liveTrackingViewModel = remember { LiveTrackingViewModel() }
    val routePlannerViewModel = remember { RoutePlannerViewModel() }
    val devicesViewModel = remember { ConnectedDevicesViewModel() }
    val communityViewModel = remember { CommunityViewModel() }

    // Drive startup session validation & strict multi-user state isolation
    LaunchedEffect(authState) {
        when (val state = authState) {
            is AuthSessionState.Checking -> {
                SessionManager.validatePersistedSession(context)
            }
            is AuthSessionState.Authenticated -> {
                WorkoutRepository.setActiveUser(state.user.id)
                RouteRepository.setActiveUser(state.user.id)
                HealthConnectRepository.setActiveUser(state.user.id)
                profileViewModel.loadProfile()
                notificationsViewModel.loadNotifications(context)
                notificationsViewModel.loadNotificationPreferences()
                discoverViewModel.refreshEvents()
                communityViewModel.initializeCommunity()

                if (backStack.lastOrNull()?.screen?.isAuthScreen() != false) {
                    backStack.clear()
                    backStack.add(NavDestination(Screen.MainContent, BottomTab.HOME))
                }
                if (initialOpenLiveTracking) {
                    if (backStack.lastOrNull()?.screen != Screen.LiveTracking) {
                        backStack.add(NavDestination(Screen.LiveTracking, BottomTab.HOME))
                    }
                } else if (initialOpenEventId != null && initialOpenEventId > 0) {
                    if (initialNotificationId != null && initialNotificationId > 0) {
                        notificationsViewModel.markAsRead(initialNotificationId)
                    }
                    raceViewModel.loadEventById(initialOpenEventId)
                    if (backStack.lastOrNull()?.screen != Screen.RaceDay) {
                        backStack.add(NavDestination(Screen.RaceDay, BottomTab.EVENTS))
                    }
                }
            }
            is AuthSessionState.Unauthenticated -> {
                WorkoutRepository.clearActiveUserCache()
                RouteRepository.clearActiveUserCache()
                HealthConnectRepository.clearActiveUserCache()
                com.kinetra.app.ui.home.DailyStepGoalManager.clearActiveUserCache()
                profileViewModel.clearUserData()
                notificationsViewModel.clearUserData()
                homeViewModel.clearUserData()
                communityViewModel.clearUserData()

                val current = backStack.lastOrNull()?.screen
                if (current == null || !current.isAuthScreen()) {
                    backStack.clear()
                    backStack.add(NavDestination(Screen.Welcome))
                }
            }
        }
    }

    fun navigateTo(screen: Screen, tab: BottomTab = selectedTab) {
        val dest = NavDestination(screen, tab)
        if (backStack.lastOrNull() != dest) {
            backStack.add(dest)
        }
    }

    fun navigateToTab(tab: BottomTab) {
        if (currentScreen == Screen.MainContent && selectedTab == tab) return

        if (tab == BottomTab.HOME) {
            backStack.clear()
            backStack.add(NavDestination(Screen.MainContent, BottomTab.HOME))
        } else {
            if (backStack.isEmpty() || backStack.first().screen != Screen.MainContent || backStack.first().tab != BottomTab.HOME) {
                backStack.clear()
                backStack.add(NavDestination(Screen.MainContent, BottomTab.HOME))
            }
            backStack.removeAll { it.screen == Screen.MainContent && it.tab == tab }
            backStack.add(NavDestination(Screen.MainContent, tab))
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (backStack.size == 1 &&
            backStack.first().screen == Screen.MainContent &&
            backStack.first().tab != BottomTab.HOME
        ) {
            backStack.clear()
            backStack.add(NavDestination(Screen.MainContent, BottomTab.HOME))
        }
    }

    fun resetToRoot() {
        if (SessionManager.isAuthenticated()) {
            backStack.clear()
            backStack.add(NavDestination(Screen.MainContent, BottomTab.HOME))
        } else {
            backStack.clear()
            backStack.add(NavDestination(Screen.Welcome))
        }
    }

    fun performLogout() {
        coroutineScope.launch {
            if (drawerState.isOpen) {
                drawerState.close()
            }
        }
        authViewModel.logout(context) {
            WorkoutRepository.clearActiveUserCache()
            profileViewModel.clearUserData()
            notificationsViewModel.clearUserData()
            homeViewModel.clearUserData()
            communityViewModel.clearUserData()
            AppearanceManager.onLogout(context)
            backStack.clear()
            backStack.add(NavDestination(Screen.Welcome))
        }
    }

    // While verifying a persisted token, show a clean loading screen — never flash another user's Home
    if (authState is AuthSessionState.Checking) {
        SessionCheckingScreen()
        return
    }

    val isAuthenticated = authState is AuthSessionState.Authenticated

    val canGoBack = drawerState.isOpen || backStack.size > 1 ||
        (backStack.size == 1 && backStack.first().screen == Screen.MainContent && backStack.first().tab != BottomTab.HOME)

    BackHandler(enabled = canGoBack) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            navigateBack()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isAuthenticated && currentScreen == Screen.MainContent,
        drawerContent = {
            if (isAuthenticated) {
                KinetraDrawerContent(
                    currentScreen = currentScreen,
                    onNavigate = { screen ->
                        coroutineScope.launch { drawerState.close() }
                        if (screen == Screen.MainContent) {
                            navigateToTab(BottomTab.HOME)
                        } else {
                            navigateTo(screen)
                        }
                    },
                    onCloseDrawer = {
                        coroutineScope.launch { drawerState.close() }
                    }
                )
            }
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                KinetraFlowingBackground()

                // Enforce auth boundary: unauthenticated devices can ONLY access auth screens
                val effectiveScreen = if (!isAuthenticated && !currentScreen.isAuthScreen()) {
                    Screen.Welcome
                } else {
                    currentScreen
                }

                when (effectiveScreen) {
                    is Screen.Welcome -> WelcomeScreen(
                        onCreateAccountClick = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignUp)
                        },
                        onSignInClick = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignIn)
                        },
                        onGoogleSignInClick = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignIn)
                        },
                        onDemoSkip = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignIn)
                        }
                    )
                    is Screen.SignIn -> SignInScreen(
                        viewModel = authViewModel,
                        onSignInSuccess = { resetToRoot() },
                        onForgotPasswordClick = { navigateTo(Screen.PasswordRecovery) },
                        onCreateAccountClick = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignUp)
                        },
                        onBack = { navigateBack() }
                    )
                    is Screen.SignUp -> SignUpScreen(
                        viewModel = authViewModel,
                        onSignUpSuccess = { resetToRoot() },
                        onSignInClick = {
                            authViewModel.clearForm()
                            navigateTo(Screen.SignIn)
                        },
                        onBack = { navigateBack() }
                    )
                    is Screen.PasswordRecovery -> PasswordRecoveryScreen(
                        viewModel = authViewModel,
                        onBackToSignIn = { navigateBack() }
                    )
                    is Screen.RaceDay -> RaceDayScreen(
                        viewModel = raceViewModel,
                        onRegisterClick = { navigateTo(Screen.RaceEntry) },
                        onBack = { navigateBack() }
                    )
                    is Screen.RaceEntry -> RaceEntryScreen(
                        viewModel = raceViewModel,
                        onSubmitSuccess = { navigateTo(Screen.RaceConfirmed) },
                        onBack = { navigateBack() }
                    )
                    is Screen.RaceConfirmed -> ConfirmedScreen(
                        viewModel = raceViewModel,
                        onReturnHome = { resetToRoot() }
                    )
                    is Screen.AiIntelligence -> AiIntelligenceScreen(
                        viewModel = aiViewModel,
                        onBack = { navigateBack() }
                    )
                    is Screen.RaceLog -> RaceLogScreen(
                        onBack = { navigateBack() }
                    )
                    is Screen.Notifications -> NotificationsScreen(
                        viewModel = notificationsViewModel,
                        onBack = { navigateBack() },
                        onOpenEvent = { eventId ->
                            raceViewModel.loadEventById(eventId)
                            navigateTo(Screen.RaceDay)
                        },
                        onOpenDeepLink = { link ->
                            when {
                                link.startsWith("kinetra://community/club/") -> {
                                    val cid = link.substringAfterLast("/").toIntOrNull()
                                    if (cid != null && cid > 0) navigateTo(Screen.ClubDetails(cid))
                                }
                                link.startsWith("kinetra://community/challenge/") -> {
                                    val chId = link.substringAfterLast("/").toIntOrNull()
                                    if (chId != null && chId > 0) navigateTo(Screen.ChallengeDetails(chId))
                                }
                                link.startsWith("kinetra://community/profile/") -> {
                                    val uid = link.substringAfterLast("/").toIntOrNull()
                                    communityViewModel.selectSection(CommunitySection.CONNECTIONS)
                                    navigateTo(Screen.Community)
                                    if (uid != null && uid > 0) communityViewModel.openAthleteProfile(uid)
                                }
                                link.startsWith("kinetra://community/connections") -> {
                                    communityViewModel.selectSection(CommunitySection.CONNECTIONS)
                                    communityViewModel.setConnectionsTab("received")
                                    navigateTo(Screen.Community)
                                }
                                link.startsWith("kinetra://community/feed") -> {
                                    communityViewModel.selectSection(CommunitySection.FEED)
                                    navigateTo(Screen.Community)
                                }
                            }
                        }
                    )
                    is Screen.EditProfile -> EditProfileScreen(
                        viewModel = profileViewModel,
                        onBack = { navigateBack() },
                        onSaveSuccess = { navigateBack() }
                    )
                    is Screen.Settings -> SettingsScreen(
                        onBack = { navigateBack() },
                        onSignOut = { performLogout() },
                        onNavigateToDevices = { navigateTo(Screen.ConnectedDevices) }
                    )
                    is Screen.OrganizerDashboard -> OrganizerDashboardScreen(
                        onBack = { navigateBack() }
                    )
                    is Screen.LiveTracking -> LiveTrackingScreen(
                        viewModel = liveTrackingViewModel,
                        onBack = { navigateBack() },
                        onDevicesClick = { navigateTo(Screen.ConnectedDevices) }
                    )
                    is Screen.RoutePlanning -> RoutePlanningScreen(
                        viewModel = routePlannerViewModel,
                        onBack = { navigateBack() },
                        onOpenRouteDetails = { route ->
                            routePlannerViewModel.inspectRoute(route)
                            navigateTo(Screen.RouteDetails)
                        },
                        onStartRouteWorkout = { route ->
                            routePlannerViewModel.prepareRouteForWorkout(route)
                            liveTrackingViewModel.setActivity(route.activityType)
                            navigateTo(Screen.LiveTracking)
                        }
                    )
                    is Screen.RouteDetails -> RouteDetailsScreen(
                        viewModel = routePlannerViewModel,
                        onBack = { navigateBack() },
                        onStartRouteWorkout = { route ->
                            routePlannerViewModel.prepareRouteForWorkout(route)
                            liveTrackingViewModel.setActivity(route.activityType)
                            navigateTo(Screen.LiveTracking)
                        }
                    )
                    is Screen.ConnectedDevices -> ConnectedDevicesScreen(
                        viewModel = devicesViewModel,
                        onBack = { navigateBack() }
                    )
                    is Screen.WorkoutHistory -> WorkoutHistoryScreen(
                        onBack = { navigateBack() },
                        onShareWorkoutClick = { session ->
                            communityViewModel.syncFinishedWorkout(session)
                            communityViewModel.selectSection(CommunitySection.FEED)
                            navigateTo(Screen.Community)
                        }
                    )
                    is Screen.MyGoals -> MyGoalsScreen(
                        onBack = { navigateBack() },
                        onViewChallengesClick = { navigateTo(Screen.Challenges) }
                    )
                    is Screen.Challenges -> ChallengesScreen(
                        onBack = { navigateBack() },
                        communityViewModel = communityViewModel,
                        onOpenChallengeDetails = { chId -> navigateTo(Screen.ChallengeDetails(chId)) },
                        onOpenCommunityChallenges = {
                            communityViewModel.selectSection(CommunitySection.CHALLENGES)
                            navigateTo(Screen.Community)
                        }
                    )
                    is Screen.Achievements -> AchievementsScreen(
                        onBack = { navigateBack() }
                    )
                    is Screen.HelpSupport -> HelpSupportScreen(
                        onBack = { navigateBack() }
                    )
                    is Screen.Community -> CommunityHomeScreen(
                        viewModel = communityViewModel,
                        onBack = { navigateBack() },
                        onOpenClubDetails = { clubId -> navigateTo(Screen.ClubDetails(clubId)) },
                        onOpenFeedDetails = { _ -> navigateTo(Screen.ActivityDetails) },
                        onOpenChallengeDetails = { chId -> navigateTo(Screen.ChallengeDetails(chId)) },
                        onOpenEventDetails = { navigateToTab(BottomTab.EVENTS) }
                    )
                    is Screen.ClubDetails -> ClubDetailsScreen(
                        clubId = effectiveScreen.clubId,
                        viewModel = communityViewModel,
                        onBack = { navigateBack() },
                        onOpenFeedDetails = { _ -> navigateTo(Screen.ActivityDetails) },
                        onOpenChallengeDetails = { chId -> navigateTo(Screen.ChallengeDetails(chId)) }
                    )
                    is Screen.ActivityDetails -> ActivityDetailsScreen(
                        viewModel = communityViewModel,
                        onBack = { navigateBack() }
                    )
                    is Screen.ChallengeDetails -> ChallengeDetailsScreen(
                        challengeId = effectiveScreen.challengeId,
                        viewModel = communityViewModel,
                        onBack = { navigateBack() }
                    )
                    is Screen.MainContent -> {
                        Scaffold(
                            bottomBar = {
                                KinetraFloatingBottomBar(
                                    selectedTab = selectedTab,
                                    onTabSelected = { navigateToTab(it) }
                                )
                            },
                            containerColor = Color.Transparent
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                            ) {
                                when (selectedTab) {
                                    BottomTab.HOME -> HomeScreen(
                                        viewModel = homeViewModel,
                                        onStartActivityClick = { activity ->
                                            liveTrackingViewModel.setActivity(activity)
                                            navigateTo(Screen.LiveTracking)
                                        },
                                        onStartRunClick = {
                                            liveTrackingViewModel.setActivity(com.kinetra.app.tracking.model.ActivityType.RUNNING)
                                            navigateTo(Screen.LiveTracking)
                                        },
                                        onRaceDetailsClick = { navigateTo(Screen.RaceDay) },
                                        onAiIntelligenceClick = { navigateTo(Screen.AiIntelligence) },
                                        onNotificationsClick = { navigateTo(Screen.Notifications) },
                                        unreadNotificationsCount = notificationsViewModel.uiState.collectAsState().value.unreadCount,
                                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                                        onCommunityClick = { navigateTo(Screen.Community) },
                                        onRoutePlanningClick = { navigateTo(Screen.RoutePlanning) }
                                    )
                                    BottomTab.HISTORY -> WorkoutHistoryScreen(
                                        onBack = { navigateToTab(BottomTab.HOME) },
                                        onShareWorkoutClick = { session ->
                                            communityViewModel.syncFinishedWorkout(session)
                                            communityViewModel.selectSection(CommunitySection.FEED)
                                            navigateTo(Screen.Community)
                                        }
                                    )
                                    BottomTab.GOALS -> MyGoalsScreen(
                                        onBack = { navigateToTab(BottomTab.HOME) },
                                        onViewChallengesClick = { navigateTo(Screen.Challenges) }
                                    )
                                    BottomTab.EVENTS -> DiscoverScreen(
                                        viewModel = discoverViewModel,
                                        onEventClick = { event ->
                                            val dto = event.rawEvent
                                            if (dto != null) {
                                                raceViewModel.selectEvent(dto)
                                            } else if (event.id > 0) {
                                                raceViewModel.loadEventById(event.id)
                                            }
                                            navigateTo(Screen.RaceDay)
                                        }
                                    )
                                    BottomTab.PROFILE -> ProfileScreen(
                                        viewModel = profileViewModel,
                                        onHistoryClick = { navigateToTab(BottomTab.HISTORY) },
                                        onSettingsClick = { navigateTo(Screen.Settings) },
                                        onOrganizerClick = { navigateTo(Screen.OrganizerDashboard) },
                                        onNotificationsClick = { navigateTo(Screen.Notifications) },
                                        onEditProfileClick = { navigateTo(Screen.EditProfile) },
                                        onGoalsClick = { navigateToTab(BottomTab.GOALS) },
                                        onAchievementsClick = { navigateTo(Screen.Achievements) },
                                        onCommunityClick = { navigateTo(Screen.Community) },
                                        onSignOutClick = { performLogout() }
                                    )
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
private fun SessionCheckingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KinetraAppBadge(size = 56.dp, cornerRadius = 14.dp)
            Text(
                text = "KINETRA",
                color = TextWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 5.sp
            )
            CircularProgressIndicator(
                color = BrandPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Verifying your session...",
                color = TextGray,
                fontSize = 13.sp
            )
        }
    }
}

/**
 * Floating rounded bottom navigation bar matching the official KINETRA visual mockup.
 *
 * Characteristics:
 * - Rounded container with 26.dp corner radius on all 4 corners.
 * - Floating-card presentation inset horizontally (14.dp) and from bottom (10.dp).
 * - System navigation & gesture insets respected via navigationBarsPadding().
 * - Translucent gradient container with theme border and soft ambient elevation.
 * - All 5 tabs preserved: Home, History, Goals, Events, Profile.
 * - Selected tab highlights with active theme accent and soft indicator pill.
 */
@Composable
private fun KinetraFloatingBottomBar(
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    val activeAccent = KinetraBurgundy

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                color = if (isDark) {
                    activeAccent.copy(alpha = 0.32f)
                } else {
                    KinetraBorderPinkGrey
                }
            ),
            shadowElevation = 10.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (isDark) listOf(
                                Color(0xFF1E0610).copy(alpha = 0.94f),
                                Color(0xFF100208).copy(alpha = 0.98f)
                            ) else listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.95f),
                                Color(0xFFFFF2F5).copy(alpha = 0.98f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomTab.values().forEach { tab ->
                        val isSelected = selectedTab == tab
                        val iconVector: ImageVector = when (tab) {
                            BottomTab.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                            BottomTab.HISTORY -> if (isSelected) Icons.Filled.History else Icons.Outlined.History
                            BottomTab.GOALS -> if (isSelected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
                            BottomTab.EVENTS -> if (isSelected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                            BottomTab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                        }

                        val tabColor = if (isSelected) {
                            activeAccent
                        } else {
                            if (isDark) Color(0xFF8E8E93) else KinetraTextMuted
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onTabSelected(tab) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 40.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) {
                                            if (isDark) activeAccent.copy(alpha = 0.18f)
                                            else Color(0xFFFFE8EF)
                                        } else {
                                            Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = tab.title,
                                    modifier = Modifier.size(22.dp),
                                    tint = tabColor
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.title,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tabColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
