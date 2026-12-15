package com.kinetra.app.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.community.ui.CommunityChallengeCard
import com.kinetra.app.community.ui.CommunityViewModel
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*

@Composable
fun ChallengesScreen(
    onBack: () -> Unit,
    communityViewModel: CommunityViewModel? = null,
    onOpenChallengeDetails: (Int) -> Unit = {},
    onOpenCommunityChallenges: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark
    val communityState = communityViewModel?.uiState?.collectAsState()?.value

    LaunchedEffect(communityViewModel) {
        communityViewModel?.loadChallenges()
    }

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
            // Screen 7 Mockup Top Bar: Trophy icon + "Challenges"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Challenges",
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Challenges",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val liveChallenges = communityState?.challenges.orEmpty()
            val featured = liveChallenges.firstOrNull()

            // Screen 7 Mockup: Featured Hero Card ("Step Up Challenge" or live featured challenge)
            ChallengeFeaturedHeroCard(
                title = featured?.title ?: "Step Up Challenge",
                subtitle = featured?.description ?: "Walk 100 km this month!",
                daysLeft = featured?.let { "${it.days_remaining} days left" } ?: "12 days left",
                onJoinClick = {
                    if (featured != null && communityViewModel != null) {
                        if (featured.is_joined) onOpenChallengeDetails(featured.id)
                        else communityViewModel.joinOrLeaveChallenge(featured.id, "join")
                    } else {
                        onOpenCommunityChallenges()
                    }
                }
            )

            // Screen 7 Mockup: "Available Challenges" Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available Challenges",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (communityViewModel != null) {
                        Text(
                            text = "Community >",
                            color = KinetraBurgundy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onOpenCommunityChallenges() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (liveChallenges.isNotEmpty() && communityViewModel != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        liveChallenges.forEach { ch ->
                            CommunityChallengeCard(
                                challenge = ch,
                                onOpenDetails = { onOpenChallengeDetails(ch.id) },
                                onJoinClick = { communityViewModel.joinOrLeaveChallenge(ch.id, "join") }
                            )
                        }
                    }
                } else {
                    // Fallback preview items when rendered standalone in @Preview
                    AvailableChallengeListItem(
                        title = "Run 50 km",
                        subtitle = "Complete a total of 50 km",
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        onJoinClick = onOpenCommunityChallenges
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    AvailableChallengeListItem(
                        title = "Cycle 100 km",
                        subtitle = "Ride 100 km this month",
                        icon = Icons.AutoMirrored.Filled.DirectionsBike,
                        onJoinClick = onOpenCommunityChallenges
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    AvailableChallengeListItem(
                        title = "Active Week",
                        subtitle = "Log activity for 5 days",
                        icon = Icons.Filled.CalendarMonth,
                        onJoinClick = onOpenCommunityChallenges
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true, name = "Challenges - Light")
@Composable
private fun ChallengesLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        ChallengesScreen(onBack = {})
    }
}
