package com.kinetra.app.community.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kinetra.app.community.model.*
import com.kinetra.app.data.SessionManager
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.theme.*
import java.util.Locale

fun sportIconFor(sport: String?): ImageVector {
    val lower = sport?.lowercase(Locale.US) ?: ""
    return when {
        lower.contains("walk") -> Icons.AutoMirrored.Filled.DirectionsWalk
        lower.contains("cycl") || lower.contains("bike") -> Icons.AutoMirrored.Filled.DirectionsBike
        lower.contains("swim") -> Icons.Filled.Pool
        lower.contains("college") -> Icons.Filled.School
        lower.contains("multi") -> Icons.Filled.EmojiEvents
        lower.contains("fitness") || lower.contains("general") -> Icons.Filled.FitnessCenter
        else -> Icons.AutoMirrored.Filled.DirectionsRun
    }
}

@Composable
fun CommunityEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val isDark = KinetraTheme.colors.isDark
    KinetraCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(KinetraBurgundy.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                color = if (isDark) Color.White else KinetraTextBlack,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = KinetraTextMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(actionLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun CollegeBadgePill(
    collegeName: String?,
    verificationStatus: String
) {
    if (collegeName.isNullOrBlank()) return
    val isVerified = verificationStatus.equals("verified", ignoreCase = true)
    val bgColor = if (isVerified) AthleticGreen.copy(alpha = 0.14f) else KinetraBurgundy.copy(alpha = 0.12f)
    val tint = if (isVerified) AthleticGreen else KinetraBurgundy

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isVerified) Icons.Filled.Verified else Icons.Filled.School,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = if (isVerified) "$collegeName · Verified" else "$collegeName · Self-Reported",
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FeedPostCard(
    item: FeedItemDto,
    onKudosClick: () -> Unit,
    onCommentClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    onReportClick: (() -> Unit)? = null
) {
    val isDark = KinetraTheme.colors.isDark
    val myUserId = SessionManager.getCurrentUserId()
    val isMine = item.user_id == myUserId
    var menuExpanded by remember { mutableStateOf(false) }

    val kudosTint by animateColorAsState(
        targetValue = if (item.has_kudos) KinetraBurgundy else KinetraTextMuted,
        label = "kudos_tint"
    )

    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() },
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(KinetraBurgundy.copy(alpha = 0.16f))
                            .border(1.dp, KinetraBurgundy.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.user_name.take(1).uppercase(),
                            color = KinetraBurgundy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.user_name,
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.activity_date.take(10),
                                color = KinetraTextMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "• ${ShareVisibility.fromApi(item.visibility).label}",
                                color = KinetraTextMuted,
                                fontSize = 11.sp
                            )
                            if (!item.club_name.isNullOrBlank()) {
                                Text(
                                    text = "• ${item.club_name}",
                                    color = KinetraBurgundy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Options",
                            tint = KinetraTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isMine && onRemoveClick != null) {
                            DropdownMenuItem(
                                text = { Text("Remove Post", color = AthleticRed) },
                                onClick = {
                                    menuExpanded = false
                                    onRemoveClick()
                                }
                            )
                        }
                        if (!isMine && onReportClick != null) {
                            DropdownMenuItem(
                                text = { Text("Report Content") },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("View Athlete Profile") },
                            onClick = {
                                menuExpanded = false
                                onAuthorClick()
                            }
                        )
                    }
                }
            }

            if (!item.college_name.isNullOrBlank()) {
                CollegeBadgePill(item.college_name, item.college_verification_status)
            }

            if (!item.caption.isNullOrBlank()) {
                Text(
                    text = item.caption,
                    color = if (isDark) Color(0xFFEAECEF) else KinetraTextCharcoal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            // Activity Summary Box (Never exposes raw GPS path)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF14161D) else Color(0xFFFFF4F7))
                    .border(
                        1.dp,
                        if (isDark) Color(0xFF282B36) else KinetraBorderPinkGrey,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = sportIconFor(item.activity_type),
                                contentDescription = null,
                                tint = KinetraBurgundy,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.activity_type.replaceFirstChar { it.uppercase() },
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!item.achievement_badge.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(AthleticAmber.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = AthleticAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = item.achievement_badge,
                                    color = AthleticAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricStatColumn("DISTANCE", CommunityFormatters.formatDistanceKm(item.distance_km), KinetraBurgundy)
                        MetricStatColumn("DURATION", CommunityFormatters.formatDurationSeconds(item.duration_seconds), if (isDark) Color.White else KinetraTextBlack)
                        MetricStatColumn(
                            label = if (item.activity_type.equals("cycling", true)) "AVG SPEED" else "AVG PACE",
                            value = CommunityFormatters.formatPrimaryActivityMetric(
                                item.activity_type,
                                item.distance_km,
                                item.duration_seconds,
                                item.average_pace,
                                item.average_speed_kmh
                            ),
                            valueColor = if (isDark) Color.White else KinetraTextBlack
                        )
                    }
                }
            }

            // Interactions Row: Kudos & Comments
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onKudosClick() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (item.has_kudos) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Give Kudos",
                            tint = kudosTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${item.kudos_count} Kudos",
                            color = kudosTint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCommentClick() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Comment,
                            contentDescription = "Comments",
                            tint = KinetraTextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "${item.comment_count} Comments",
                            color = KinetraTextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Text(
                    text = "Details >",
                    color = KinetraBurgundy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MetricStatColumn(label: String, value: String, valueColor: Color) {
    Column {
        Text(
            text = label,
            color = KinetraTextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ClubSummaryCard(
    club: ClubDto,
    onOpenClub: () -> Unit,
    onJoinOrRequest: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenClub() },
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KinetraBurgundy.copy(alpha = 0.14f))
                            .border(1.dp, KinetraBurgundy.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sportIconFor(club.category),
                            contentDescription = null,
                            tint = KinetraBurgundy,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = club.name,
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = club.category,
                                color = KinetraBurgundy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "• ${club.member_count} members",
                                color = KinetraTextMuted,
                                fontSize = 11.sp
                            )
                            if (club.isPrivate) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Private",
                                    tint = KinetraTextMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                when {
                    club.isAdmin -> StatusBadgeChip("ADMIN", KinetraBurgundy)
                    club.isMember -> StatusBadgeChip("JOINED", AthleticGreen)
                    club.isPending -> StatusBadgeChip("PENDING", AthleticAmber)
                    else -> {
                        Button(
                            onClick = onJoinOrRequest,
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = if (club.isPrivate) "Request" else "Join",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = club.description,
                color = KinetraTextMuted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )

            if (!club.college_name.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = KinetraBurgundy,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = club.college_name,
                        color = KinetraBurgundy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadgeChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LeaderboardRowCard(
    entry: LeaderboardEntryDto,
    sport: String,
    onAthleteClick: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    val borderColor = when {
        entry.is_current_user -> KinetraBurgundy
        entry.rank == 1 -> AthleticAmber.copy(alpha = 0.65f)
        else -> if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey
    }

    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAthleteClick() },
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Rank Badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when (entry.rank) {
                            1 -> AthleticAmber.copy(alpha = 0.2f)
                            2 -> Color(0xFFB0BEC5).copy(alpha = 0.2f)
                            3 -> Color(0xFFCD7F32).copy(alpha = 0.2f)
                            else -> KinetraBurgundy.copy(alpha = 0.12f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${entry.rank}",
                    color = when (entry.rank) {
                        1 -> AthleticAmber
                        else -> if (isDark) Color.White else KinetraTextBlack
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (entry.is_current_user) "${entry.user_name} (You)" else entry.user_name,
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val deltaLabel = CommunityFormatters.formatRankChangeLabel(entry.rank_change)
                    val deltaColor = when {
                        (entry.rank_change ?: 0) > 0 -> AthleticGreen
                        (entry.rank_change ?: 0) < 0 -> AthleticRed
                        else -> KinetraTextMuted
                    }
                    Text(
                        text = deltaLabel,
                        color = deltaColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                val subDetails = buildList {
                    add("${entry.workouts_count} workouts")
                    add(CommunityFormatters.formatDurationSeconds(entry.total_duration_seconds))
                    if (sport == "running" && !entry.best_pace.isNullOrBlank()) {
                        add("PR Pace ${entry.best_pace}")
                    } else if (sport == "cycling" && entry.average_speed_kmh != null) {
                        add("${entry.average_speed_kmh} km/h")
                    } else if (sport == "walking" && entry.verified_steps != null) {
                        add("${entry.verified_steps} steps")
                    }
                }.joinToString(" · ")

                Text(
                    text = subDetails,
                    color = KinetraTextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!entry.college_name.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    CollegeBadgePill(entry.college_name, entry.college_verification_status)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CommunityFormatters.formatDistanceKm(entry.total_distance_km),
                    color = KinetraBurgundy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun CommunityChallengeCard(
    challenge: ChallengeDto,
    onOpenDetails: () -> Unit,
    onJoinClick: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() },
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(KinetraBurgundy.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = sportIconFor(challenge.sport_category),
                            contentDescription = null,
                            tint = KinetraBurgundy,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = challenge.title,
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${challenge.sport_category} · ${challenge.challenge_type.replaceFirstChar { it.uppercase() }} · ${challenge.days_remaining}d left",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                if (challenge.is_completed) {
                    StatusBadgeChip("COMPLETED", AthleticGreen)
                } else if (challenge.is_joined) {
                    StatusBadgeChip("ACTIVE", KinetraBurgundy)
                } else {
                    Button(
                        onClick = onJoinClick,
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Join", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = challenge.description,
                color = KinetraTextMuted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!challenge.event_title.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Linked Event: ${challenge.event_title}",
                        color = KinetraBurgundy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (challenge.is_joined) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${CommunityFormatters.formatChallengeMetricTarget(challenge.goal_metric, challenge.my_progress)} / ${CommunityFormatters.formatChallengeMetricTarget(challenge.goal_metric, challenge.target_value)}",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${(challenge.progressFraction * 100).toInt()}%",
                            color = if (challenge.is_completed) AthleticGreen else KinetraBurgundy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { challenge.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (challenge.is_completed) AthleticGreen else KinetraBurgundy,
                        trackColor = if (isDark) Color(0xFF282B36) else Color(0xFFF2E6E9)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Target: ${CommunityFormatters.formatChallengeMetricTarget(challenge.goal_metric, challenge.target_value)}",
                        color = KinetraBurgundy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${challenge.participant_count} joined",
                        color = KinetraTextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ShareActivityDialog(
    activities: List<BackendActivityDto>,
    myClubs: List<ClubDto>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onShare: (activityId: Int, visibility: ShareVisibility, clubId: Int?, caption: String) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    var selectedActivity by remember(activities) { mutableStateOf(activities.firstOrNull { it.share_id == null } ?: activities.firstOrNull()) }
    var selectedVisibility by remember { mutableStateOf(ShareVisibility.PUBLIC) }
    var selectedClub by remember(myClubs) { mutableStateOf(myClubs.firstOrNull()) }
    var caption by remember { mutableStateOf("") }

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Share Activity",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Activities stay private unless you explicitly choose to share them. GPS route coordinates are never exposed.",
                    color = KinetraTextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                if (activities.isEmpty()) {
                    Text(
                        text = "Complete a GPS-tracked Run, Walk, or Ride workout first to share it with the community.",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text("Select Workout", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    LazyColumn(modifier = Modifier.heightIn(max = 150.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activities) { act ->
                            val isSel = selectedActivity?.id == act.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) KinetraBurgundy.copy(alpha = 0.14f) else (if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1)))
                                    .border(
                                        width = if (isSel) 1.dp else 0.dp,
                                        color = if (isSel) KinetraBurgundy else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedActivity = act }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${act.activity_type.replaceFirstChar { it.uppercase() }} · ${CommunityFormatters.formatDistanceKm(act.distance_km)}",
                                        color = if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${act.activity_date.take(10)} · ${CommunityFormatters.formatDurationSeconds(act.duration_seconds)}",
                                        color = KinetraTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                if (act.share_id != null) {
                                    StatusBadgeChip("SHARED", AthleticGreen)
                                }
                            }
                        }
                    }

                    Text("Who Can See This?", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShareVisibility.entries.forEach { vis ->
                            val sel = selectedVisibility == vis
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) KinetraBurgundy.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { selectedVisibility = vis }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = sel,
                                    onClick = { selectedVisibility = vis },
                                    colors = RadioButtonDefaults.colors(selectedColor = KinetraBurgundy)
                                )
                                Column {
                                    Text(vis.label, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(vis.description, color = KinetraTextMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    if (selectedVisibility == ShareVisibility.CLUB) {
                        if (myClubs.isEmpty()) {
                            Text("Join a club first to share directly to a club.", color = AthleticRed, fontSize = 12.sp)
                        } else {
                            Text("Select Club", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            myClubs.forEach { club ->
                                val isClubSel = selectedClub?.id == club.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isClubSel) KinetraBurgundy.copy(alpha = 0.14f) else Color.Transparent)
                                        .clickable { selectedClub = club }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = isClubSel, onClick = { selectedClub = club })
                                    Text(club.name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 500) caption = it },
                        label = { Text("Caption (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val act = selectedActivity ?: return@Button
                            onShare(
                                act.id,
                                selectedVisibility,
                                if (selectedVisibility == ShareVisibility.CLUB) selectedClub?.id else null,
                                caption
                            )
                        },
                        enabled = !isSubmitting && selectedActivity != null &&
                            (selectedVisibility != ShareVisibility.CLUB || selectedClub != null),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text(if (isSubmitting) "Sharing..." else "Share", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AthleteProfileDialog(
    athlete: AthleteProfileDto,
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onConnectionAction: ((String) -> Unit)? = null,
    onBlockUser: () -> Unit,
    onReportUser: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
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
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(KinetraBurgundy.copy(alpha = 0.16f))
                        .border(2.dp, KinetraBurgundy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = athlete.name.take(1).uppercase(),
                        color = KinetraBurgundy,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = athlete.name,
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${athlete.location ?: "Athlete"} · ${athlete.preferred_sports ?: "Fitness"}",
                    color = KinetraTextMuted,
                    fontSize = 12.sp
                )

                if (!athlete.college_name.isNullOrBlank()) {
                    CollegeBadgePill(athlete.college_name, athlete.college_verification_status)
                }

                if (!athlete.bio.isNullOrBlank()) {
                    Text(
                        text = athlete.bio,
                        color = if (isDark) Color(0xFFD5D7E0) else KinetraTextCharcoal,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricStatColumn("WORKOUTS", "${athlete.validated_workouts_count}", KinetraBurgundy)
                    MetricStatColumn("DISTANCE", CommunityFormatters.formatDistanceKm(athlete.validated_total_km), if (isDark) Color.White else KinetraTextBlack)
                    MetricStatColumn("CONNECTIONS", "${athlete.connections_count}", if (isDark) Color.White else KinetraTextBlack)
                }

                if (athlete.clubs.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Clubs", color = KinetraTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        athlete.clubs.take(3).forEach { cl ->
                            Text("• ${cl.name} (${cl.category})", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp)
                        }
                    }
                }

                if (athlete.achievements.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Public Achievements", color = KinetraTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        athlete.achievements.take(3).forEach { ach ->
                            Text("• ${ach.badge}: ${ach.title}", color = AthleticAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (athlete.shared_activities.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Shared Activities", color = KinetraTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        athlete.shared_activities.take(3).forEach { sa ->
                            Text(
                                "• ${sa.activity_type.replaceFirstChar { it.uppercase() }} · ${CommunityFormatters.formatDistanceKm(sa.distance_km)}",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (!athlete.is_self) {
                    if (onConnectionAction != null) {
                        when (athlete.connection_status) {
                            "connected" -> OutlinedButton(
                                onClick = { onConnectionAction("remove_connection") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Connected (Tap to Remove)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            "pending_sent" -> OutlinedButton(
                                onClick = { onConnectionAction("cancel_connection") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Request Sent (Tap to Cancel)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            "pending_received" -> Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onConnectionAction("accept_connection") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Accept", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onConnectionAction("decline_connection") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Decline", fontSize = 12.sp)
                                }
                            }
                            else -> Button(
                                onClick = { onConnectionAction("request_connection") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Send Connection Request", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = onToggleFollow,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (athlete.is_following) Color(0xFF2B2E3A) else KinetraBurgundy
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (athlete.is_following) "Following (Tap to Unfollow)" else "Follow Athlete",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReportUser,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Report", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onBlockUser,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticRed),
                            border = BorderStroke(1.dp, AthleticRed.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Block User", fontSize = 12.sp)
                        }
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Close", color = KinetraTextMuted)
                }
            }
        }
    }
}

@Composable
fun CommunityPrefsDialog(
    profile: AthleteProfileDto?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (UpdateCommunityPrefsRequest) -> Unit
) {
    val isDark = KinetraTheme.colors.isDark
    val prefs = profile?.preferences ?: CommunityPrefsDto()

    var collegeName by remember(profile) { mutableStateOf(profile?.college_name ?: "") }
    var defaultVis by remember(prefs) { mutableStateOf(ShareVisibility.fromApi(prefs.default_activity_visibility)) }
    var notifyClubs by remember(prefs) { mutableStateOf(prefs.notify_club_requests) }
    var notifySocial by remember(prefs) { mutableStateOf(prefs.notify_social_interactions) }
    var notifyChallenges by remember(prefs) { mutableStateOf(prefs.notify_challenges) }
    var notifyLeaderboard by remember(prefs) { mutableStateOf(prefs.notify_leaderboard) }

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
                Text(
                    text = "Community & Privacy Settings",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = collegeName,
                    onValueChange = { collegeName = it },
                    label = { Text("College / University Affiliation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text(
                    text = "College affiliation is marked as Verified only if your registered email belongs to a recognized academic domain; otherwise it displays clearly as Self-Reported.",
                    color = KinetraTextMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )

                HorizontalDivider()

                Text("Community Notifications", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                PrefSwitchRow("Club requests & approvals", notifyClubs) { notifyClubs = it }
                PrefSwitchRow("Kudos & comments", notifySocial) { notifySocial = it }
                PrefSwitchRow("Challenge milestones", notifyChallenges) { notifyChallenges = it }
                PrefSwitchRow("Leaderboard rank updates", notifyLeaderboard) { notifyLeaderboard = it }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(
                                UpdateCommunityPrefsRequest(
                                    college_name = collegeName.trim(),
                                    default_activity_visibility = defaultVis.apiValue,
                                    notify_club_requests = notifyClubs,
                                    notify_social_interactions = notifySocial,
                                    notify_challenges = notifyChallenges,
                                    notify_leaderboard = notifyLeaderboard
                                )
                            )
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                    ) {
                        Text(if (isSubmitting) "Saving..." else "Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val isDark = KinetraTheme.colors.isDark
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KinetraBurgundy)
        )
    }
}
