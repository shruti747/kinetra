package com.kinetra.app.ui.profile

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOrganizerClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onEditProfileClick: () -> Unit = {},
    onGoalsClick: () -> Unit = {},
    onAchievementsClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onSignOutClick: () -> Unit = onSettingsClick
) {
    val state by viewModel.uiState.collectAsState()
    val workouts by com.kinetra.app.tracking.repository.WorkoutRepository.workouts.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadProfile()
    }

    val profileBitmap = remember(state.profilePhoto) {
        if (state.profilePhoto.isNotEmpty()) {
            runCatching {
                val parsedUri = Uri.parse(state.profilePhoto)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = android.graphics.ImageDecoder.createSource(context.contentResolver, parsedUri)
                    android.graphics.ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, parsedUri)
                }
            }.getOrNull()
        } else null
    }

    val totalKm = remember(workouts) {
        workouts.sumOf { it.distanceMeters } / 1000.0
    }
    val activitiesDisplay = if (workouts.isNotEmpty()) "${workouts.size}" else "42"
    val distanceDisplay = if (totalKm > 0.0) String.format(java.util.Locale.US, "%.1f km", totalKm) else "120 km"

    ProfileScreenContent(
        state = state,
        profileBitmap = profileBitmap,
        activitiesCount = activitiesDisplay,
        totalDistanceDisplay = distanceDisplay,
        onHistoryClick = onHistoryClick,
        onSettingsClick = onSettingsClick,
        onOrganizerClick = onOrganizerClick,
        onNotificationsClick = onNotificationsClick,
        onEditProfileClick = onEditProfileClick,
        onGoalsClick = onGoalsClick,
        onAchievementsClick = onAchievementsClick,
        onCommunityClick = onCommunityClick,
        onSignOutClick = onSignOutClick
    )
}

@Composable
internal fun ProfileScreenContent(
    state: ProfileUiState,
    profileBitmap: Bitmap?,
    activitiesCount: String = "42",
    totalDistanceDisplay: String = "120 km",
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOrganizerClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onGoalsClick: () -> Unit = {},
    onAchievementsClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onSignOutClick: () -> Unit = onSettingsClick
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
            // Screen 5 Mockup Top Bar: "Profile" title left, Settings gear right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profile",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )

                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = if (isDark) Color.White else KinetraTextBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Screen 5 Mockup: Centered Avatar with Burgundy Border + Name & Email
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1C1E26) else Color(0xFFFFF0F4))
                        .border(3.dp, KinetraBurgundy, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (profileBitmap != null) {
                        Image(
                            bitmap = profileBitmap.asImageBitmap(),
                            contentDescription = "Profile Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Athlete Avatar",
                            tint = if (isDark) Color.White else KinetraTextBlack,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = state.name.ifBlank { "Shruti S." },
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = state.email.ifBlank { "athlete@kinetra.com" },
                    color = KinetraTextMuted,
                    fontSize = 12.sp
                )
            }

            // Screen 5 Mockup: 3 Stat Cards in a row (Activities, Total Distance, Events)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AthleteStatCard(
                    value = activitiesCount,
                    label = "Activities",
                    modifier = Modifier.weight(1f)
                )
                AthleteStatCard(
                    value = totalDistanceDisplay,
                    label = "Total Distance",
                    modifier = Modifier.weight(1f)
                )
                AthleteStatCard(
                    value = "12",
                    label = "Events",
                    modifier = Modifier.weight(1f)
                )
            }

            // Screen 5 Mockup: Profile Navigation Menu Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .border(
                        1.dp,
                        if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Column {
                    ProfileMenuItemRow(
                        title = "Edit Profile",
                        icon = Icons.Filled.Edit,
                        onClick = onEditProfileClick
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    ProfileMenuItemRow(
                        title = "My Goals",
                        icon = Icons.Filled.Flag,
                        onClick = onGoalsClick
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    ProfileMenuItemRow(
                        title = "Achievements",
                        icon = Icons.Filled.EmojiEvents,
                        onClick = onAchievementsClick
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    ProfileMenuItemRow(
                        title = "Community & Clubs",
                        icon = Icons.Filled.Groups,
                        onClick = onCommunityClick
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    ProfileMenuItemRow(
                        title = "Notifications",
                        icon = Icons.Filled.Notifications,
                        onClick = onNotificationsClick
                    )
                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    ProfileMenuItemRow(
                        title = "Settings",
                        icon = Icons.Filled.Settings,
                        onClick = onSettingsClick
                    )
                }
            }

            // Screen 5 Mockup: Full-Width Burgundy "Log Out" Button
            KinetraBurgundyButton(
                text = "Log Out",
                onClick = onSignOutClick,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun ProfileMenuButton(
    title: String,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentTintSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = BrandAccentText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    color = TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = BrandAccentText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val previewProfileState = ProfileUiState(
    name = "Alex Morgan",
    email = "alex.morgan@kinetra.app",
    phone = "+44 7700 900123",
    location = "London, UK",
    sports = "Running · Cycling",
    bio = "Training for sub-45 10K and spring half marathon.",
    weeklyKm = "28.5 km",
    nextGoal = "35 km Weekly Distance",
    personalRecords = listOf(
        "5K" to "18:42",
        "10K" to "46:12",
        "Half Marathon" to "1:38:04"
    ),
    unreadNotificationsCount = 2
)

@Preview(showBackground = true, name = "Profile Screen - Light")
@Composable
private fun ProfileScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        ProfileScreenContent(
            state = previewProfileState,
            profileBitmap = null,
            onHistoryClick = {},
            onSettingsClick = {},
            onOrganizerClick = {},
            onNotificationsClick = {},
            onEditProfileClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Profile Screen - Dark")
@Composable
private fun ProfileScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        ProfileScreenContent(
            state = previewProfileState,
            profileBitmap = null,
            onHistoryClick = {},
            onSettingsClick = {},
            onOrganizerClick = {},
            onNotificationsClick = {},
            onEditProfileClick = {}
        )
    }
}
