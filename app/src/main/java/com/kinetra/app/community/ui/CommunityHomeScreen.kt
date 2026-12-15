package com.kinetra.app.community.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kinetra.app.community.model.*
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraIconButton
import com.kinetra.app.ui.theme.*

@Composable
fun CommunityHomeScreen(
    viewModel: CommunityViewModel,
    onBack: () -> Unit,
    onOpenClubDetails: (Int) -> Unit,
    onOpenFeedDetails: (FeedItemDto) -> Unit,
    onOpenChallengeDetails: (Int) -> Unit,
    onOpenEventDetails: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isDark = KinetraTheme.colors.isDark

    var showShareDialog by remember { mutableStateOf(false) }
    var showCreateClubDialog by remember { mutableStateOf(false) }
    var showCreateChallengeDialog by remember { mutableStateOf(false) }
    var showPrefsDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.initializeCommunity()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KinetraIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                        size = 40.dp
                    )
                    Column {
                        Text(
                            text = "KINETRA · SOCIAL",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Community",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KinetraIconButton(
                        icon = Icons.Filled.Share,
                        onClick = {
                            viewModel.loadMyActivitiesForSharing()
                            showShareDialog = true
                        },
                        contentDescription = "Share Activity",
                        tint = KinetraBurgundy,
                        size = 38.dp
                    )
                    KinetraIconButton(
                        icon = Icons.Filled.Tune,
                        onClick = {
                            viewModel.loadSelfProfile()
                            showPrefsDialog = true
                        },
                        contentDescription = "Community Preferences",
                        size = 38.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Section Tabs (Feed, Clubs, Rankings, Challenges, College)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommunitySection.entries.forEach { section ->
                    val selected = state.activeSection == section
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (selected) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
                            .border(
                                1.dp,
                                if (selected) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                RoundedCornerShape(50.dp)
                            )
                            .clickable { viewModel.selectSection(section) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = section.label,
                            color = if (selected) Color.White else if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Transient banner messages
            state.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                BannerAlert(text = msg, isError = false, onDismiss = { viewModel.dismissMessages() })
            }
            state.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                BannerAlert(text = err, isError = true, onDismiss = { viewModel.dismissMessages() })
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section Content
            Box(modifier = Modifier.weight(1f)) {
                when (state.activeSection) {
                    CommunitySection.FEED -> FeedTabContent(
                        state = state,
                        onScopeChange = { viewModel.setFeedScope(it) },
                        onRefresh = { viewModel.loadFeed(refresh = true) },
                        onLoadMore = { viewModel.loadFeed(refresh = false) },
                        onShareClick = {
                            viewModel.loadMyActivitiesForSharing()
                            showShareDialog = true
                        },
                        onKudos = { viewModel.toggleReaction(it) },
                        onOpenDetails = { item ->
                            viewModel.openFeedItemDetails(item)
                            onOpenFeedDetails(item)
                        },
                        onAuthorClick = { viewModel.openAthleteProfile(it) },
                        onRemovePost = { viewModel.removeSharedActivity(it) },
                        onReportPost = { reportTarget = "share" to it }
                    )

                    CommunitySection.CONNECTIONS -> ConnectionsTabContent(
                        state = state,
                        onTabChange = { viewModel.setConnectionsTab(it) },
                        onSearchChange = { viewModel.setConnectionSearchQuery(it) },
                        onOpenAthlete = { viewModel.openAthleteProfile(it) },
                        onAction = { action, uid, cid ->
                            viewModel.performConnectionAction(action, targetUserId = uid, connectionId = cid)
                        }
                    )

                    CommunitySection.CLUBS -> ClubsTabContent(
                        state = state,
                        onTabChange = { viewModel.setClubsTab(it) },
                        onCategoryChange = { viewModel.setClubCategory(it) },
                        onQueryChange = { viewModel.setClubSearchQuery(it) },
                        onCreateClubClick = { showCreateClubDialog = true },
                        onOpenClub = onOpenClubDetails,
                        onJoinOrRequest = { club ->
                            val action = if (club.isPrivate) "request" else "join"
                            viewModel.manageClubMembership(club.id, action)
                        }
                    )

                    CommunitySection.LEADERBOARDS -> LeaderboardsTabContent(
                        state = state,
                        onUpdateFilters = { scope, period, sport, clubId ->
                            viewModel.updateLeaderboardFilters(
                                scope = scope,
                                period = period,
                                sport = sport,
                                clubId = clubId
                            )
                        },
                        onAthleteClick = { viewModel.openAthleteProfile(it) }
                    )

                    CommunitySection.CHALLENGES -> ChallengesTabContent(
                        state = state,
                        onFilterChange = { f, s -> viewModel.setChallengeFilters(f, s) },
                        onCreateChallengeClick = { showCreateChallengeDialog = true },
                        onOpenDetails = onOpenChallengeDetails,
                        onJoinClick = { viewModel.joinOrLeaveChallenge(it, "join") }
                    )

                    CommunitySection.COLLEGE -> IntercollegeTabContent(
                        state = state,
                        onSetupCollegeClick = { showPrefsDialog = true },
                        onCreateCollegeClubClick = { showCreateClubDialog = true },
                        onOpenChallenge = onOpenChallengeDetails,
                        onJoinChallenge = { viewModel.joinOrLeaveChallenge(it, "join") },
                        onOpenEvents = onOpenEventDetails,
                        onOpenClub = onOpenClubDetails
                    )
                }
            }
        }
    }

    if (showShareDialog) {
        ShareActivityDialog(
            activities = state.myActivities,
            myClubs = state.myClubs,
            isSubmitting = state.isSubmitting,
            onDismiss = { showShareDialog = false },
            onShare = { actId, vis, clubId, caption ->
                viewModel.shareActivity(actId, vis, clubId, caption) {
                    showShareDialog = false
                }
            }
        )
    }

    if (showCreateClubDialog) {
        CreateClubDialog(
            defaultCollege = state.selfProfile?.college_name ?: "",
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreateClubDialog = false },
            onCreate = { name, desc, cat, isPriv, college, selectedState, selectedCity ->
                viewModel.createClub(name, desc, cat, isPriv, college, selectedState, selectedCity) { club ->
                    showCreateClubDialog = false
                    onOpenClubDetails(club.id)
                }
            }
        )
    }

    if (showCreateChallengeDialog) {
        CreateChallengeDialog(
            defaultCollege = state.selfProfile?.college_name ?: "",
            myClubs = state.myClubs.filter { it.isModeratorOrAdmin },
            isSubmitting = state.isSubmitting,
            onDismiss = { showCreateChallengeDialog = false },
            onCreate = { title, desc, sport, type, metric, target, days, clubId, college ->
                viewModel.createChallenge(title, desc, sport, type, metric, target, days, clubId, college) {
                    showCreateChallengeDialog = false
                }
            }
        )
    }

    if (showPrefsDialog) {
        CommunityPrefsDialog(
            profile = state.selfProfile,
            isSubmitting = state.isSubmitting,
            onDismiss = { showPrefsDialog = false },
            onSave = { req ->
                viewModel.updateCommunityPrefs(req) {
                    showPrefsDialog = false
                }
            }
        )
    }

    state.inspectedAthlete?.let { athlete ->
        AthleteProfileDialog(
            athlete = athlete,
            onDismiss = { viewModel.closeAthleteProfile() },
            onToggleFollow = { viewModel.toggleFollowAthlete(athlete.user_id, athlete.is_following) },
            onConnectionAction = { action ->
                viewModel.performConnectionAction(
                    action = action,
                    targetUserId = athlete.user_id,
                    connectionId = athlete.connection_id
                )
            },
            onBlockUser = { viewModel.blockUser(athlete.user_id) },
            onReportUser = {
                reportTarget = "user" to athlete.user_id
                viewModel.closeAthleteProfile()
            }
        )
    }

    reportTarget?.let { (type, id) ->
        ReportContentDialog(
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                viewModel.reportContent(type, id, reason)
                reportTarget = null
            }
        )
    }
}

@Composable
private fun BannerAlert(text: String, isError: Boolean, onDismiss: () -> Unit) {
    val bg = if (isError) AthleticRed.copy(alpha = 0.14f) else AthleticGreen.copy(alpha = 0.14f)
    val tint = if (isError) AthleticRed else AthleticGreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Dismiss",
            tint = tint,
            modifier = Modifier
                .size(16.dp)
                .clickable { onDismiss() }
        )
    }
}

@Composable
private fun FeedTabContent(
    state: CommunityUiState,
    onScopeChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onShareClick: () -> Unit,
    onKudos: (Int) -> Unit,
    onOpenDetails: (FeedItemDto) -> Unit,
    onAuthorClick: (Int) -> Unit,
    onRemovePost: (Int) -> Unit,
    onReportPost: (Int) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All Posts", "friends" to "Friends", "mine" to "My Shared").forEach { (key, label) ->
                    val sel = state.feedScope == key
                    FilterPill(label = label, selected = sel, isDark = isDark) { onScopeChange(key) }
                }
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = KinetraBurgundy, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.feedLoading && state.feedItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KinetraBurgundy)
            }
        } else if (state.feedItems.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.DynamicFeed,
                title = "No Shared Activities Yet",
                subtitle = "Completed workouts stay private by default. Tap below to share a workout with friends, a club, or the KINETRA community.",
                actionLabel = "Share a Workout",
                onActionClick = onShareClick
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.feedItems, key = { it.share_id }) { item ->
                    FeedPostCard(
                        item = item,
                        onKudosClick = { onKudos(item.share_id) },
                        onCommentClick = { onOpenDetails(item) },
                        onAuthorClick = { onAuthorClick(item.user_id) },
                        onOpenDetails = { onOpenDetails(item) },
                        onRemoveClick = { onRemovePost(item.share_id) },
                        onReportClick = { onReportPost(item.share_id) }
                    )
                }
                item {
                    if (state.feedItems.size >= 15) {
                        TextButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                            Text("Load Older Posts", color = KinetraBurgundy, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ClubsTabContent(
    state: CommunityUiState,
    onTabChange: (String) -> Unit,
    onCategoryChange: (ClubCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onCreateClubClick: () -> Unit,
    onOpenClub: (Int) -> Unit,
    onJoinOrRequest: (ClubDto) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    val displayedClubs = if (state.clubsTab == "my") state.myClubs else state.discoverClubs

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill("Discover Clubs", state.clubsTab == "discover", isDark) { onTabChange("discover") }
                FilterPill("My Clubs (${state.myClubs.size})", state.clubsTab == "my", isDark) { onTabChange("my") }
            }

            Button(
                onClick = onCreateClubClick,
                colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create Club", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.clubSearchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Search clubs or colleges...", fontSize = 13.sp, color = KinetraTextMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = KinetraTextMuted, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        if (state.clubsTab == "discover") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClubCategory.entries.forEach { cat ->
                    FilterPill(cat.apiValue, state.clubCategory == cat, isDark) { onCategoryChange(cat) }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.clubsLoading && displayedClubs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KinetraBurgundy)
            }
        } else if (displayedClubs.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.Groups,
                title = if (state.clubsTab == "my") "No Joined Clubs Yet" else "No Clubs Found",
                subtitle = if (state.clubsTab == "my") "Discover a running, cycling, or college club to join fellow athletes." else "Be the first athlete to launch a sports club in this category!",
                actionLabel = "Create a Club",
                onActionClick = onCreateClubClick
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedClubs, key = { it.id }) { club ->
                    ClubSummaryCard(
                        club = club,
                        onOpenClub = { onOpenClub(club.id) },
                        onJoinOrRequest = { onJoinOrRequest(club) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LeaderboardsTabContent(
    state: CommunityUiState,
    onUpdateFilters: (scope: String, period: String, sport: String, clubId: Int) -> Unit,
    onAthleteClick: (Int) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Scope chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("global" to "Global", "friends" to "Friends", "club" to "My Club", "college" to "College").forEach { (key, label) ->
                FilterPill(label, state.leaderboardScope == key, isDark) {
                    onUpdateFilters(key, state.leaderboardPeriod, state.leaderboardSport, state.leaderboardClubId)
                }
            }
        }

        // Period + Sport row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("running" to "Running", "walking" to "Walking", "cycling" to "Cycling").forEach { (key, label) ->
                    FilterPill(label, state.leaderboardSport == key, isDark) {
                        onUpdateFilters(state.leaderboardScope, state.leaderboardPeriod, key, state.leaderboardClubId)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("weekly" to "Week", "monthly" to "Month").forEach { (key, label) ->
                    FilterPill(label, state.leaderboardPeriod == key, isDark) {
                        onUpdateFilters(state.leaderboardScope, key, state.leaderboardSport, state.leaderboardClubId)
                    }
                }
            }
        }

        if (state.leaderboardScope == "club" && state.myClubs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.myClubs.forEach { cl ->
                    FilterPill(cl.name, state.leaderboardClubId == cl.id, isDark) {
                        onUpdateFilters("club", state.leaderboardPeriod, state.leaderboardSport, cl.id)
                    }
                }
            }
        }

        if (state.leaderboardLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KinetraBurgundy)
            }
        } else if (state.leaderboardEntries.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.Leaderboard,
                title = "No Validated Rankings Yet",
                subtitle = "Rankings calculate strictly from verified GPS and wearable-tracked KINETRA ${state.leaderboardSport} activities during this ${state.leaderboardPeriod} window."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.leaderboardEntries, key = { it.user_id }) { entry ->
                    LeaderboardRowCard(
                        entry = entry,
                        sport = state.leaderboardSport,
                        onAthleteClick = { onAthleteClick(entry.user_id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ChallengesTabContent(
    state: CommunityUiState,
    onFilterChange: (String, String) -> Unit,
    onCreateChallengeClick: () -> Unit,
    onOpenDetails: (Int) -> Unit,
    onJoinClick: (Int) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "All", "joined" to "Joined", "completed" to "Completed", "club" to "Club", "college" to "College").forEach { (key, label) ->
                    FilterPill(label, state.challengeFilter == key, isDark) { onFilterChange(key, state.challengeSport) }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onCreateChallengeClick,
                colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("New", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (state.challengesLoading && state.challenges.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KinetraBurgundy)
            }
        } else if (state.challenges.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.EmojiEvents,
                title = "No Challenges Here",
                subtitle = "Try switching filters or create your own community fitness challenge!",
                actionLabel = "Create Challenge",
                onActionClick = onCreateChallengeClick
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.challenges, key = { it.id }) { ch ->
                    CommunityChallengeCard(
                        challenge = ch,
                        onOpenDetails = { onOpenDetails(ch.id) },
                        onJoinClick = { onJoinClick(ch.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun IntercollegeTabContent(
    state: CommunityUiState,
    onSetupCollegeClick: () -> Unit,
    onCreateCollegeClubClick: () -> Unit,
    onOpenChallenge: (Int) -> Unit,
    onJoinChallenge: (Int) -> Unit,
    onOpenEvents: () -> Unit,
    onOpenClub: (Int) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    val collegeClubs = state.discoverClubs.filter { it.category.equals("College Sports", true) || !it.college_name.isNullOrBlank() }
    val collegeChallenges = state.challenges.filter { it.challenge_type == "college" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // College Identity Banner
        KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Intercollege Sports Hub",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Edit",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onSetupCollegeClick() }
                    )
                }

                val college = state.selfProfile?.college_name
                val status = state.selfProfile?.college_verification_status ?: "none"
                if (college.isNullOrBlank()) {
                    Text(
                        text = "Add your college or university in Community Settings to represent your institution in campus challenges and leaderboards.",
                        color = KinetraTextMuted,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = onSetupCollegeClick,
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Set College Affiliation", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    CollegeBadgePill(college, status)
                    Text(
                        text = if (status == "verified") "Your institutional email domain verifies your campus affiliation." else "Displayed as self-reported unless verified with an academic email domain.",
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Text("Intercollege Challenges", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (collegeChallenges.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.EmojiEvents,
                title = "No Active Intercollege Challenges",
                subtitle = "Intercollege challenges appear here."
            )
        } else {
            collegeChallenges.forEach { ch ->
                CommunityChallengeCard(
                    challenge = ch,
                    onOpenDetails = { onOpenChallenge(ch.id) },
                    onJoinClick = { onJoinChallenge(ch.id) }
                )
            }
        }

        if (state.collegeEvents.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Competition Events", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Explore All >", color = KinetraBurgundy, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpenEvents() })
            }
            state.collegeEvents.forEach { ev ->
                KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ev.title, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${ev.sport} · ${ev.event_date} · ${ev.venue}", color = KinetraTextMuted, fontSize = 12.sp)
                        if (!ev.linked_challenge_title.isNullOrBlank()) {
                            Text(
                                text = "Linked Challenge: ${ev.linked_challenge_title}",
                                color = KinetraBurgundy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { ev.linked_challenge_id?.let(onOpenChallenge) }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("College Sports Clubs", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("+ Create", color = KinetraBurgundy, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onCreateCollegeClubClick() })
        }

        if (collegeClubs.isEmpty()) {
            CommunityEmptyCard(
                icon = Icons.Filled.Groups,
                title = "No College Clubs Yet",
                subtitle = "Start a sports club for your campus team!",
                actionLabel = "Create College Club",
                onActionClick = onCreateCollegeClubClick
            )
        } else {
            collegeClubs.forEach { club ->
                ClubSummaryCard(club = club, onOpenClub = { onOpenClub(club.id) }, onJoinOrRequest = { })
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun FilterPill(label: String, selected: Boolean, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(if (selected) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
            .border(
                1.dp,
                if (selected) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(50.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else if (isDark) Color.White else KinetraTextBlack,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CreateClubDialog(
    defaultCollege: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, category: ClubCategory, isPrivate: Boolean, college: String, state: String, city: String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ClubCategory.RUNNING) }
    var isPrivate by remember { mutableStateOf(false) }
    var college by remember { mutableStateOf(defaultCollege) }
    var selectedState by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("") }
    var showStatePicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }

    val isNameValid = name.trim().length >= 3
    val isDescValid = desc.trim().isNotEmpty()
    val isStateValid = IndianLocationCatalog.isValidState(selectedState)
    val isCityValid = IndianLocationCatalog.isValidCityForState(selectedState, selectedCity)
    val canSubmit = !isSubmitting && isNameValid && isDescValid && isStateValid && isCityValid

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Create Sports Club", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Club Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description *") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)

                Text("Sport Category", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClubCategory.creatableCategories.forEach { cat ->
                        FilterPill(cat.apiValue, category == cat, isDark) { category = cat }
                    }
                }

                OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text("College / Institution (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                // State Dropdown (Required)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "State / Union Territory *",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF14161D) else Color(0xFFF6F6F8))
                            .border(
                                1.dp,
                                if (isStateValid) KinetraBurgundy.copy(alpha = 0.6f)
                                else if (isDark) Color(0xFF2E3240) else KinetraBorderPinkGrey,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { showStatePicker = true }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedState.ifBlank { "Select State / UT" },
                            color = if (selectedState.isNotBlank()) (if (isDark) Color.White else KinetraTextBlack) else KinetraTextMuted,
                            fontSize = 13.sp,
                            fontWeight = if (selectedState.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Select State",
                            tint = KinetraTextMuted
                        )
                    }
                    if (!isStateValid) {
                        Text("State selection is required.", color = KinetraTextMuted, fontSize = 11.sp)
                    }
                }

                // Dependent City Dropdown (Required, disabled until State selected)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "City *",
                        color = if (isStateValid) (if (isDark) Color.White else KinetraTextBlack) else KinetraTextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (!isStateValid) (if (isDark) Color(0xFF121318) else Color(0xFFEEEEF1))
                                else if (isDark) Color(0xFF14161D) else Color(0xFFF6F6F8)
                            )
                            .border(
                                1.dp,
                                if (isCityValid) KinetraBurgundy.copy(alpha = 0.6f)
                                else if (isDark) Color(0xFF2E3240) else KinetraBorderPinkGrey,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = isStateValid) { showCityPicker = true }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                !isStateValid -> "Select a State first"
                                selectedCity.isNotBlank() -> selectedCity
                                else -> "Select City in $selectedState"
                            },
                            color = if (selectedCity.isNotBlank()) (if (isDark) Color.White else KinetraTextBlack) else KinetraTextMuted,
                            fontSize = 13.sp,
                            fontWeight = if (selectedCity.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Select City",
                            tint = if (isStateValid) KinetraTextMuted else KinetraTextMuted.copy(alpha = 0.4f)
                        )
                    }
                    if (isStateValid && !isCityValid) {
                        Text("Please select a City in $selectedState.", color = AthleticAmber, fontSize = 11.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Private Club", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Requires admin approval or invite code to join", color = KinetraTextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KinetraBurgundy)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onCreate(name.trim(), desc.trim(), category, isPrivate, college.trim(), selectedState, selectedCity) },
                        enabled = canSubmit,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text(if (isSubmitting) "Creating..." else "Create", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showStatePicker) {
        SearchableLocationPickerDialog(
            title = "Select State / Union Territory",
            searchLabel = "Search Indian State or UT",
            options = IndianLocationCatalog.allStates,
            selectedOption = selectedState,
            onDismiss = { showStatePicker = false },
            onSelect = { chosen ->
                if (!chosen.equals(selectedState, ignoreCase = true)) {
                    selectedState = chosen
                    selectedCity = "" // Clear previously selected city when state changes
                }
                showStatePicker = false
            }
        )
    }

    if (showCityPicker && isStateValid) {
        SearchableLocationPickerDialog(
            title = "Select City in $selectedState",
            searchLabel = "Search city in $selectedState",
            options = IndianLocationCatalog.citiesForState(selectedState),
            selectedOption = selectedCity,
            onDismiss = { showCityPicker = false },
            onSelect = { chosen ->
                selectedCity = chosen
                showCityPicker = false
            }
        )
    }
}

@Composable
private fun SearchableLocationPickerDialog(
    title: String,
    searchLabel: String,
    options: List<String>,
    selectedOption: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        val q = query.trim()
        if (q.isEmpty()) options else options.filter { it.contains(q, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = title,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(searchLabel) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = "No matching locations found.",
                        color = KinetraTextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it }) { item ->
                            val isSelected = item.equals(selectedOption, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) KinetraBurgundy.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item,
                                    color = if (isSelected) KinetraBurgundy else (if (isDark) Color.White else KinetraTextBlack),
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = KinetraBurgundy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun CreateChallengeDialog(
    defaultCollege: String,
    myClubs: List<ClubDto>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, sport: String, type: String, metric: String, target: Double, days: Int, clubId: Int?, college: String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf("Running") }
    var type by remember { mutableStateOf("individual") }
    var metric by remember { mutableStateOf("distance_km") }
    var targetText by remember { mutableStateOf("25") }
    var daysText by remember { mutableStateOf("30") }
    var selectedClubId by remember(myClubs) { mutableStateOf<Int?>(myClubs.firstOrNull()?.id) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Challenge", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Challenge Title *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description *") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)

                Text("Sport", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Running", "Walking", "Cycling", "Multi-Sport").forEach { s ->
                        FilterPill(s, sport == s, isDark) { sport = s }
                    }
                }

                Text("Challenge Type", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("individual" to "Individual", "team" to "Team", "college" to "College", "club" to "Club").forEach { (k, l) ->
                        if (k != "club" || myClubs.isNotEmpty()) {
                            FilterPill(l, type == k, isDark) { type = k }
                        }
                    }
                }

                Text("Goal Measurement", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("distance_km" to "Distance (km)", "workouts_count" to "Workouts", "active_minutes" to "Minutes").forEach { (k, l) ->
                        FilterPill(l, metric == k, isDark) { metric = k }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = targetText, onValueChange = { targetText = it }, label = { Text("Target") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = daysText, onValueChange = { daysText = it }, label = { Text("Days") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val target = targetText.toDoubleOrNull() ?: 25.0
                            val days = daysText.toIntOrNull() ?: 30
                            onCreate(title, desc, sport, type, metric, target, days, if (type == "club") selectedClubId else null, defaultCollege)
                        },
                        enabled = !isSubmitting && title.trim().length >= 3 && desc.isNotBlank() && (targetText.toDoubleOrNull() ?: 0.0) > 0,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text(if (isSubmitting) "Creating..." else "Create", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var reason by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Report Content", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for report") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onSubmit(reason) },
                        enabled = reason.trim().length >= 3,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text("Submit", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionsTabContent(
    state: CommunityUiState,
    onTabChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenAthlete: (Int) -> Unit,
    onAction: (action: String, userId: Int, connectionId: Int?) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val tabs = listOf(
            "discover" to "Discover",
            "connections" to "My Connections",
            "received" to if (state.pendingConnectionRequestsCount > 0) "Requests (${state.pendingConnectionRequestsCount})" else "Requests",
            "sent" to "Sent"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEach { (key, label) ->
                FilterPill(label, state.connectionsTab == key, isDark) { onTabChange(key) }
            }
        }

        if (state.connectionsTab == "discover" || state.connectionsTab == "connections") {
            OutlinedTextField(
                value = state.connectionSearchQuery,
                onValueChange = onSearchChange,
                label = { Text("Search athletes by name, sport, or city") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.connectionsLoading && state.connectionAthletes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KinetraBurgundy)
            }
        } else if (state.connectionAthletes.isEmpty()) {
            val emptyTitle = when (state.connectionsTab) {
                "connections" -> "No Connections Yet"
                "received" -> "No Incoming Requests"
                "sent" -> "No Sent Requests"
                else -> "No Athletes Found"
            }
            val emptyMsg = when (state.connectionsTab) {
                "connections" -> "Discover athletes and send connection requests to build your KINETRA circle."
                "received" -> "Incoming connection requests from other athletes will appear here."
                "sent" -> "Outgoing connection requests awaiting a response will appear here."
                else -> "Try adjusting your search query."
            }
            CommunityEmptyCard(icon = Icons.Filled.People, title = emptyTitle, subtitle = emptyMsg)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.connectionAthletes, key = { "${state.connectionsTab}_${it.user_id}" }) { athlete ->
                    KinetraCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAthlete(athlete.user_id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(KinetraBurgundy.copy(alpha = 0.16f))
                                        .border(1.dp, KinetraBurgundy.copy(alpha = 0.4f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = athlete.name.take(1).uppercase(),
                                        color = KinetraBurgundy,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = athlete.name,
                                        color = if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            athlete.preferred_sports?.takeIf { it.isNotBlank() },
                                            athlete.location?.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ").ifBlank { "KINETRA Athlete" },
                                        color = KinetraTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            when (athlete.connection_status) {
                                "connected" -> OutlinedButton(
                                    onClick = { onAction("remove_connection", athlete.user_id, athlete.connection_id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Connected", fontSize = 11.sp)
                                }
                                "pending_sent" -> OutlinedButton(
                                    onClick = { onAction("cancel_connection", athlete.user_id, athlete.connection_id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Cancel", fontSize = 11.sp)
                                }
                                "pending_received" -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { onAction("accept_connection", athlete.user_id, athlete.connection_id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Accept", color = Color.White, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onAction("decline_connection", athlete.user_id, athlete.connection_id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Decline", fontSize = 11.sp)
                                    }
                                }
                                else -> Button(
                                    onClick = { onAction("request_connection", athlete.user_id, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Connect", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
