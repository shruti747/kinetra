package com.kinetra.app.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*
import java.util.Locale

@Composable
fun MyGoalsScreen(
    onBack: () -> Unit,
    onViewChallengesClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val isDark = KinetraTheme.colors.isDark
    val workouts by WorkoutRepository.workouts.collectAsState()
    val weekAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
    val weeklyKm = workouts
        .filter { it.endTimeMillis >= weekAgo || it.startTimeMillis >= weekAgo }
        .sumOf { it.distanceMeters } / 1000.0
    val targetKm = 35.0
    val progress = (weeklyKm / targetKm).toFloat().coerceIn(0f, 1f)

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
            // Screen 6 Mockup Top Bar: Target/Track icon + "Goals" + "+" Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TrackChanges,
                        contentDescription = "Goals",
                        tint = KinetraBurgundy,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Goals",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Add button in burgundy circle
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KinetraBurgundy)
                        .clickable { onViewChallengesClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add Goal",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Circular Progress Ring computed from real logged distance
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                GoalsOverallProgressRing(
                    progress = progress
                )
            }

            // Weekly Goal Card computed from real 7-day activities
            WeeklyGoalMetricCard(
                currentKm = String.format(Locale.US, "%.1f", weeklyKm),
                targetKm = "35",
                progress = progress
            )

            // Screen 6 Mockup: Your Goals Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Goals",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "View All >",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onViewChallengesClick() }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Run Distance Goal
                YourGoalCardItem(
                    title = "Run",
                    progressText = "34 / 50 km",
                    progress = 0.68f,
                    icon = Icons.Filled.DirectionsRun
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Burn Calories Goal
                YourGoalCardItem(
                    title = "Burn 2000 Calories",
                    progressText = "1200 / 2000 kcal",
                    progress = 0.60f,
                    icon = Icons.Filled.LocalFireDepartment
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true, name = "Goals - Light")
@Composable
private fun MyGoalsLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        MyGoalsScreen(onBack = {})
    }
}
