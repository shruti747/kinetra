package com.kinetra.app.community.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.kinetra.app.community.model.*
import com.kinetra.app.data.SessionManager
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraIconButton
import com.kinetra.app.ui.theme.*

@Composable
fun ActivityDetailsScreen(
    viewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isDark = KinetraTheme.colors.isDark
    val item = state.selectedFeedItem
    val myUserId = SessionManager.getCurrentUserId()

    var commentText by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }

    LaunchedEffect(item?.share_id) {
        item?.share_id?.let { viewModel.loadComments(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KinetraIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                        size = 40.dp
                    )
                    Column {
                        Text("ACTIVITY POST", color = BrandAccentText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(item?.user_name ?: "Workout Details", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (item == null) {
                CommunityEmptyCard(
                    icon = Icons.Filled.DynamicFeed,
                    title = "Activity Unavailable",
                    subtitle = "This shared post may have been removed."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FeedPostCard(
                            item = item,
                            onKudosClick = { viewModel.toggleReaction(item.share_id) },
                            onCommentClick = {},
                            onAuthorClick = { viewModel.openAthleteProfile(item.user_id) },
                            onOpenDetails = {},
                            onRemoveClick = {
                                viewModel.removeSharedActivity(item.share_id)
                                onBack()
                            },
                            onReportClick = { reportTarget = "share" to item.share_id }
                        )
                    }

                    // Reaction Picker Strip
                    item {
                        KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Reactions (${state.reactions.size})", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("kudos" to "Kudos", "fire" to "Fire", "clap" to "Bravo", "trophy" to "Champion").forEach { (key, label) ->
                                        val isMyRx = item.my_reaction == key
                                        FilterPill(label, isMyRx, isDark) { viewModel.toggleReaction(item.share_id, key) }
                                    }
                                }
                                if (state.reactions.isNotEmpty()) {
                                    Text(
                                        text = state.reactions.joinToString(", ") { "${it.user_name} (${it.reaction_type})" },
                                        color = KinetraTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Comments (${state.comments.size})",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.commentsLoading && state.comments.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = KinetraBurgundy, modifier = Modifier.size(24.dp))
                            }
                        }
                    } else if (state.comments.isEmpty()) {
                        item {
                            Text("No comments yet. Encourage your fellow athlete!", color = KinetraTextMuted, fontSize = 12.sp)
                        }
                    } else {
                        items(state.comments, key = { it.id }) { comment ->
                            KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = comment.user_name,
                                                color = if (isDark) Color.White else KinetraTextBlack,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { viewModel.openAthleteProfile(comment.user_id) }
                                            )
                                            Text(comment.created_at.take(16), color = KinetraTextMuted, fontSize = 10.sp)
                                        }
                                        Text(comment.comment_text, color = if (isDark) Color(0xFFE0E2EC) else KinetraTextCharcoal, fontSize = 13.sp)
                                    }

                                    if (comment.user_id == myUserId || item.user_id == myUserId) {
                                        IconButton(onClick = { viewModel.deleteComment(item.share_id, comment.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Comment", tint = AthleticRed, modifier = Modifier.size(16.dp))
                                        }
                                    } else {
                                        IconButton(onClick = { reportTarget = "comment" to comment.id }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.Flag, contentDescription = "Report Comment", tint = KinetraTextMuted, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Comment Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 500) commentText = it },
                        placeholder = { Text("Add a supportive comment...", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            viewModel.addComment(item.share_id, commentText) {
                                commentText = ""
                            }
                        },
                        enabled = commentText.isNotBlank() && !state.isSubmitting,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (commentText.isNotBlank()) KinetraBurgundy else KinetraBurgundy.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post Comment", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    reportTarget?.let { (t, id) ->
        ReportContentDialog(onDismiss = { reportTarget = null }) { reason ->
            viewModel.reportContent(t, id, reason)
            reportTarget = null
        }
    }
}

@Composable
fun ChallengeDetailsScreen(
    challengeId: Int,
    viewModel: CommunityViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isDark = KinetraTheme.colors.isDark
    val details = state.selectedChallengeDetails
    val ch = details?.challenge

    LaunchedEffect(challengeId) {
        viewModel.loadChallengeDetails(challengeId)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    Text("CHALLENGE DETAILS", color = BrandAccentText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(ch?.title ?: "Loading Challenge...", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (state.challengeDetailsLoading && ch == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KinetraBurgundy)
                }
            } else if (ch == null) {
                CommunityEmptyCard(
                    icon = Icons.Filled.EmojiEvents,
                    title = "Challenge Unavailable",
                    subtitle = state.errorMessage ?: "Unable to load challenge details."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero summary + Progress Card
                    item {
                        KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${ch.sport_category} · ${ch.challenge_type.replaceFirstChar { it.uppercase() }}", color = KinetraBurgundy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("${ch.days_remaining} days left", color = KinetraTextMuted, fontSize = 12.sp)
                                }

                                Text(ch.description, color = if (isDark) Color(0xFFE0E2EC) else KinetraTextCharcoal, fontSize = 14.sp, lineHeight = 20.sp)

                                Text(
                                    text = "Window: ${ch.start_date.take(10)} to ${ch.end_date.take(10)}",
                                    color = KinetraTextMuted,
                                    fontSize = 11.sp
                                )

                                if (!ch.reward_badge.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = AthleticAmber, modifier = Modifier.size(18.dp))
                                        Text("Reward Badge: ${ch.reward_badge}", color = AthleticAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (ch.is_joined) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "Your Progress: ${CommunityFormatters.formatChallengeMetricTarget(ch.goal_metric, ch.my_progress)} / ${CommunityFormatters.formatChallengeMetricTarget(ch.goal_metric, ch.target_value)}",
                                                color = if (isDark) Color.White else KinetraTextBlack,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text("${(ch.progressFraction * 100).toInt()}%", color = if (ch.is_completed) AthleticGreen else KinetraBurgundy, fontWeight = FontWeight.ExtraBold)
                                        }
                                        LinearProgressIndicator(
                                            progress = { ch.progressFraction },
                                            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)),
                                            color = if (ch.is_completed) AthleticGreen else KinetraBurgundy,
                                            trackColor = if (isDark) Color(0xFF282B36) else Color(0xFFF2E6E9)
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.joinOrLeaveChallenge(ch.id, "leave") },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed),
                                        border = BorderStroke(1.dp, AthleticRed.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Leave Challenge", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.joinOrLeaveChallenge(ch.id, "join") },
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Join Challenge", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Validated Activities Contributed
                    if (ch.is_joined) {
                        item {
                            Text(
                                text = "Validated Activities Counted (${details.my_contributions.size})",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (details.my_contributions.isEmpty()) {
                            item {
                                Text(
                                    text = "Complete a GPS-tracked ${ch.sport_category} workout in KINETRA to contribute automatically without duplicates.",
                                    color = KinetraTextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            items(details.my_contributions, key = { it.activity_id }) { c ->
                                KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(
                                                text = "${c.activity_type.replaceFirstChar { it.uppercase() }} · ${CommunityFormatters.formatDistanceKm(c.distance_km)}",
                                                color = if (isDark) Color.White else KinetraTextBlack,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(c.activity_date.take(16), color = KinetraTextMuted, fontSize = 11.sp)
                                        }
                                        Text(
                                            text = "+${CommunityFormatters.formatChallengeMetricTarget(ch.goal_metric, c.contributed_value)}",
                                            color = AthleticGreen,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Challenge Participants Leaderboard
                    item {
                        Text(
                            text = "Participants (${details.leaderboard.size})",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (details.leaderboard.isEmpty()) {
                        item {
                            Text("Be the first athlete to join this challenge!", color = KinetraTextMuted, fontSize = 12.sp)
                        }
                    } else {
                        items(details.leaderboard, key = { it.user_id }) { row ->
                            KinetraCard(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.openAthleteProfile(row.user_id) },
                                borderColor = if (row.is_current_user) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("#${row.rank}", color = KinetraBurgundy, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                        Column {
                                            Text(if (row.is_current_user) "${row.user_name} (You)" else row.user_name, color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            if (!row.college_name.isNullOrBlank()) {
                                                CollegeBadgePill(row.college_name, row.college_verification_status)
                                            }
                                        }
                                    }
                                    Text(
                                        text = CommunityFormatters.formatChallengeMetricTarget(ch.goal_metric, row.progress),
                                        color = if (row.is_completed) AthleticGreen else KinetraBurgundy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
