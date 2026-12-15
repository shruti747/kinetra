package com.kinetra.app.community.ui

import androidx.compose.foundation.BorderStroke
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
import com.kinetra.app.data.SessionManager
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraIconButton
import com.kinetra.app.ui.theme.*

@Composable
fun ClubDetailsScreen(
    clubId: Int,
    viewModel: CommunityViewModel,
    onBack: () -> Unit,
    onOpenFeedDetails: (FeedItemDto) -> Unit,
    onOpenChallengeDetails: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isDark = KinetraTheme.colors.isDark
    val details = state.selectedClubDetails
    val club = details?.club
    val myUserId = SessionManager.getCurrentUserId()

    var selectedTab by remember { mutableStateOf("Feed") }
    var showEditDialog by remember { mutableStateOf(false) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showInviteCodeDialog by remember { mutableStateOf(false) }
    var showInviteConnDialog by remember { mutableStateOf(false) }
    var showPostAnnouncementDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }

    LaunchedEffect(clubId) {
        viewModel.loadClubDetails(clubId)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar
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
                    KinetraIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                        size = 40.dp
                    )
                    Column {
                        Text(
                            text = club?.category?.uppercase() ?: "SPORTS CLUB",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = club?.name ?: "Loading Club...",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (club?.isAdmin == true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KinetraIconButton(
                            icon = Icons.Filled.Edit,
                            onClick = { showEditDialog = true },
                            contentDescription = "Edit Club",
                            size = 36.dp
                        )
                        KinetraIconButton(
                            icon = Icons.Filled.Archive,
                            onClick = { showArchiveConfirm = true },
                            contentDescription = "Archive Club",
                            tint = AthleticRed,
                            size = 36.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (state.clubDetailsLoading && club == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KinetraBurgundy)
                }
            } else if (club == null) {
                CommunityEmptyCard(
                    icon = Icons.Filled.ErrorOutline,
                    title = "Club Unavailable",
                    subtitle = state.errorMessage ?: "Unable to load club information."
                )
            } else {
                // Hero Card
                KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(sportIconFor(club.category), contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(22.dp))
                                Text("${club.member_count} members · ${club.visibility.replaceFirstChar { it.uppercase() }}", color = KinetraTextMuted, fontSize = 12.sp)
                            }
                            StatusBadgeChip(
                                label = when {
                                    club.isAdmin -> "ADMIN"
                                    club.isModeratorOrAdmin -> "MODERATOR"
                                    club.isMember -> "MEMBER"
                                    club.isPending -> "REQUESTED"
                                    else -> "OPEN"
                                },
                                color = if (club.isMember) AthleticGreen else KinetraBurgundy
                            )
                        }

                        Text(club.description, color = if (isDark) Color(0xFFE0E2EC) else KinetraTextCharcoal, fontSize = 13.sp, lineHeight = 18.sp)

                        if (!club.college_name.isNullOrBlank()) {
                            CollegeBadgePill(club.college_name, "self_reported")
                        }

                        if (club.isModeratorOrAdmin && !club.invite_code.isNullOrBlank()) {
                            Text(
                                text = "Private Invite Code: ${club.invite_code}",
                                color = KinetraBurgundy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Action buttons
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when {
                                club.isMember -> {
                                    if (!club.isAdmin) {
                                        OutlinedButton(
                                            onClick = { viewModel.manageClubMembership(club.id, "leave") },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed),
                                            border = BorderStroke(1.dp, AthleticRed.copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Leave Club", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                    if (!club.isPrivate || club.isModeratorOrAdmin) {
                                        Button(
                                            onClick = { showInviteConnDialog = true },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Invite", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                                details.my_pending_invite != null -> {
                                    Button(
                                        onClick = { viewModel.respondToClubInvite(club.id, accept = true) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Accept Invite", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.respondToClubInvite(club.id, accept = false) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Decline", fontSize = 12.sp)
                                    }
                                }
                                club.isPending -> {
                                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                                        Text("Membership Request Pending Approval", fontSize = 12.sp)
                                    }
                                }
                                club.isPrivate -> {
                                    Button(
                                        onClick = { viewModel.manageClubMembership(club.id, "request") },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Request to Join", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showInviteCodeDialog = true },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Use Code", fontSize = 12.sp)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { viewModel.manageClubMembership(club.id, "join") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Join Club", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Club sub-tabs
                val tabNames = buildList {
                    add("Feed")
                    add("Announcements")
                    add("Leaderboard")
                    add("Challenges")
                    add("Members (${details.members.size})")
                    if (club.isModeratorOrAdmin && details.pending_requests.isNotEmpty()) {
                        add("Requests (${details.pending_requests.size})")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabNames.forEach { tab ->
                        FilterPill(tab, selectedTab.startsWith(tab.substringBefore(" ")), isDark) { selectedTab = tab }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.weight(1f)) {
                    when {
                        selectedTab == "Feed" -> {
                            if (state.clubFeed.isEmpty()) {
                                CommunityEmptyCard(
                                    icon = Icons.Filled.DynamicFeed,
                                    title = "No Club Posts Yet",
                                    subtitle = "Members can share completed workouts directly to ${club.name}."
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(state.clubFeed, key = { it.share_id }) { post ->
                                        FeedPostCard(
                                            item = post,
                                            onKudosClick = { viewModel.toggleReaction(post.share_id) },
                                            onCommentClick = {
                                                viewModel.openFeedItemDetails(post)
                                                onOpenFeedDetails(post)
                                            },
                                            onAuthorClick = { viewModel.openAthleteProfile(post.user_id) },
                                            onOpenDetails = {
                                                viewModel.openFeedItemDetails(post)
                                                onOpenFeedDetails(post)
                                            },
                                            onRemoveClick = if (post.user_id == myUserId || club.isModeratorOrAdmin) {
                                                { viewModel.removeSharedActivity(post.share_id) }
                                            } else null,
                                            onReportClick = { reportTarget = "share" to post.share_id }
                                        )
                                    }
                                }
                            }
                        }

                        selectedTab == "Announcements" -> {
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                details.activity_summary?.let { sum ->
                                    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                        Text("30-Day Club Activity Summary", color = BrandAccentText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${sum.total_workouts} workouts", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(CommunityFormatters.formatDistanceKm(sum.total_distance_km), color = KinetraBurgundy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("${sum.active_members} active", color = KinetraTextMuted, fontSize = 12.sp)
                                        }
                                    }
                                }
                                if (club.isModeratorOrAdmin) {
                                    Button(
                                        onClick = { showPostAnnouncementDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Post Club Announcement", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                if (details.announcements.isEmpty()) {
                                    CommunityEmptyCard(
                                        icon = Icons.Filled.Campaign,
                                        title = "No Announcements Yet",
                                        subtitle = "Club admins and moderators can post updates and meetup notices here."
                                    )
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(details.announcements, key = { it.id }) { ann ->
                                            KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                                                Text(ann.title, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(ann.message, color = if (isDark) Color(0xFFD4D7E0) else KinetraTextCharcoal, fontSize = 12.sp)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text("By ${ann.author_name} · ${ann.created_at}", color = KinetraTextMuted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        selectedTab == "Leaderboard" -> {
                            if (state.clubLeaderboard.isEmpty()) {
                                CommunityEmptyCard(
                                    icon = Icons.Filled.Leaderboard,
                                    title = "No Club Rankings Yet",
                                    subtitle = "Validated running activities recorded by club members this week appear here."
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(state.clubLeaderboard, key = { it.user_id }) { entry ->
                                        LeaderboardRowCard(entry, "running") { viewModel.openAthleteProfile(entry.user_id) }
                                    }
                                }
                            }
                        }

                        selectedTab == "Challenges" -> {
                            if (details.challenges.isEmpty()) {
                                CommunityEmptyCard(
                                    icon = Icons.Filled.EmojiEvents,
                                    title = "No Club Challenges Yet",
                                    subtitle = "Club admins and moderators can launch club-only challenges from the Challenges tab."
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(details.challenges, key = { it.id }) { ch ->
                                        KinetraCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenChallengeDetails(ch.id) },
                                            contentPadding = PaddingValues(14.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ch.title, color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                    Text("${ch.sport_category} · ${ch.participant_count} joined", color = KinetraTextMuted, fontSize = 12.sp)
                                                }
                                                Button(
                                                    onClick = { viewModel.joinOrLeaveChallenge(ch.id, "join") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text(if (ch.is_joined) "Joined" else "Join", color = Color.White, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        selectedTab.startsWith("Members") -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(details.members, key = { it.user_id }) { m ->
                                    ClubMemberRow(
                                        member = m,
                                        viewerIsAdmin = club.isAdmin,
                                        isSelf = m.user_id == myUserId,
                                        onClick = { viewModel.openAthleteProfile(m.user_id) },
                                        onPromote = { viewModel.manageClubMembership(club.id, "promote_moderator", targetUserId = m.user_id) },
                                        onDemote = { viewModel.manageClubMembership(club.id, "demote_member", targetUserId = m.user_id) },
                                        onRemove = { viewModel.manageClubMembership(club.id, "remove_member", targetUserId = m.user_id) }
                                    )
                                }
                            }
                        }

                        selectedTab.startsWith("Requests") -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(details.pending_requests, key = { it.request_id }) { req ->
                                    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(req.user_name, color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            if (!req.college_name.isNullOrBlank()) {
                                                CollegeBadgePill(req.college_name, req.college_verification_status)
                                            }
                                            if (!req.message.isNullOrBlank()) {
                                                Text("\"${req.message}\"", color = KinetraTextMuted, fontSize = 12.sp)
                                            }
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { viewModel.manageClubMembership(club.id, "approve_request", requestId = req.request_id) },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.buttonColors(containerColor = AthleticGreen)
                                                ) {
                                                    Text("Approve", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.manageClubMembership(club.id, "reject_request", requestId = req.request_id) },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed)
                                                ) {
                                                    Text("Reject", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInviteCodeDialog && club != null) {
        var code by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showInviteCodeDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter Invite Code", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("8-character invite code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showInviteCodeDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.manageClubMembership(club.id, "join", inviteCode = code)
                                showInviteCodeDialog = false
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                        ) {
                            Text("Join", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showInviteConnDialog && club != null && details != null) {
        Dialog(onDismissRequest = { showInviteConnDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Invite Connections", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    if (details.invitable_connections.isEmpty()) {
                        Text("No eligible connections to invite right now.", color = KinetraTextMuted, fontSize = 12.sp)
                    } else {
                        details.invitable_connections.take(8).forEach { conn ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(conn.name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Button(
                                    onClick = {
                                        viewModel.inviteConnectionToClub(club.id, conn.user_id)
                                        showInviteConnDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Invite", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { showInviteConnDialog = false }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                }
            }
        }
    }

    if (showPostAnnouncementDialog && club != null) {
        var annTitle by remember { mutableStateOf("") }
        var annMsg by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showPostAnnouncementDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Post Club Announcement", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annMsg, onValueChange = { annMsg = it }, label = { Text("Message *") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showPostAnnouncementDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.postClubAnnouncement(club.id, annTitle.trim(), annMsg.trim())
                                showPostAnnouncementDialog = false
                            },
                            enabled = annTitle.trim().isNotEmpty() && annMsg.trim().isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                        ) {
                            Text("Publish", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && club != null) {
        EditClubDialog(
            club = club,
            isSubmitting = state.isSubmitting,
            onDismiss = { showEditDialog = false },
            onSave = { name, desc, cat, isPriv, college ->
                viewModel.updateClub(club.id, name, desc, cat, isPriv, college) {
                    showEditDialog = false
                }
            }
        )
    }

    if (showArchiveConfirm && club != null) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text("Archive ${club.name}?") },
            text = { Text("Archiving hides this club from discovery and stops new activity sharing to it. This cannot be undone from the app.") },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirm = false
                    viewModel.archiveClub(club.id) { onBack() }
                }) {
                    Text("Archive", color = AthleticRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text("Cancel") }
            }
        )
    }

    reportTarget?.let { (t, id) ->
        ReportContentDialog(onDismiss = { reportTarget = null }) { reason ->
            viewModel.reportContent(t, id, reason)
            reportTarget = null
        }
    }
}

@Composable
private fun ClubMemberRow(
    member: ClubMemberDto,
    viewerIsAdmin: Boolean,
    isSelf: Boolean,
    onClick: () -> Unit,
    onPromote: () -> Unit,
    onDemote: () -> Unit,
    onRemove: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var menuOpen by remember { mutableStateOf(false) }

    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KinetraBurgundy.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(member.name.take(1).uppercase(), color = KinetraBurgundy, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(member.name, color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(member.role.replaceFirstChar { it.uppercase() }, color = KinetraBurgundy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (viewerIsAdmin && !isSelf && member.role != "admin") {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Manage Member", tint = KinetraTextMuted)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (member.role == "member") {
                            DropdownMenuItem(text = { Text("Promote to Moderator") }, onClick = { menuOpen = false; onPromote() })
                        } else {
                            DropdownMenuItem(text = { Text("Set as Member") }, onClick = { menuOpen = false; onDemote() })
                        }
                        DropdownMenuItem(text = { Text("Remove from Club", color = AthleticRed) }, onClick = { menuOpen = false; onRemove() })
                    }
                }
            }
        }
    }
}

@Composable
private fun EditClubDialog(
    club: ClubDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String, cat: ClubCategory, isPrivate: Boolean, college: String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var name by remember { mutableStateOf(club.name) }
    var desc by remember { mutableStateOf(club.description) }
    var category by remember { mutableStateOf(ClubCategory.fromApi(club.category)) }
    var isPrivate by remember { mutableStateOf(club.isPrivate) }
    var college by remember { mutableStateOf(club.college_name ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Edit Club", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Club Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClubCategory.creatableCategories.forEach { cat ->
                        FilterPill(cat.apiValue, category == cat, isDark) { category = cat }
                    }
                }
                OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text("College (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Private Club", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp)
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it }, colors = SwitchDefaults.colors(checkedTrackColor = KinetraBurgundy))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onSave(name, desc, category, isPrivate, college) },
                        enabled = !isSubmitting && name.trim().length >= 3 && desc.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
