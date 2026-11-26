package com.kinetra.app.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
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
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*

@Composable
fun ChallengesScreen(onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark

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

            // Screen 7 Mockup: Featured Hero Card ("Step Up Challenge")
            ChallengeFeaturedHeroCard(
                title = "Step Up Challenge",
                subtitle = "Walk 100 km this month!",
                daysLeft = "12 days left",
                onJoinClick = { }
            )

            // Screen 7 Mockup: "Available Challenges" Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Available Challenges",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Run 50 km
                AvailableChallengeListItem(
                    title = "Run 50 km",
                    subtitle = "Complete a total of 50 km",
                    icon = Icons.Filled.DirectionsRun,
                    onJoinClick = { }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Cycle 100 km
                AvailableChallengeListItem(
                    title = "Cycle 100 km",
                    subtitle = "Ride 100 km this month",
                    icon = Icons.Filled.DirectionsBike,
                    onJoinClick = { }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Active Week
                AvailableChallengeListItem(
                    title = "Active Week",
                    subtitle = "Log activity for 5 days",
                    icon = Icons.Filled.CalendarMonth,
                    onJoinClick = { }
                )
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
