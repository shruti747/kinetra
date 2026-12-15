package com.kinetra.app.ui.profile

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.tracking.audio.AnnouncementFrequency
import com.kinetra.app.tracking.audio.AudioCoachingManager
import com.kinetra.app.ui.components.*
import kotlinx.coroutines.launch
import com.kinetra.app.ui.theme.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToDevices: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val appearance by AppearanceManager.settings.collectAsState()
    val audioCoachingSettings by AudioCoachingManager.settings.collectAsState()
    val activeDevice by com.kinetra.app.wearable.WearableManager.activeDevice.collectAsState()
    val isPhoneFallback by com.kinetra.app.wearable.WearableManager.isUsingPhoneFallback.collectAsState()
    val isDark = KinetraTheme.colors.isDark

    var notificationsEnabled by remember { mutableStateOf(true) }
    var locationServicesEnabled by remember { mutableStateOf(true) }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = KinetraBurgundy,
        uncheckedThumbColor = KinetraTextMuted,
        uncheckedTrackColor = if (isDark) Color(0xFF242732) else Color(0xFFEBDDE0),
        uncheckedBorderColor = Color.Transparent
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Screen 9 Mockup Top Bar: Back arrow + "Settings"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isDark) Color.White else KinetraTextBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Settings",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Screen 9 Mockup: "Appearance" Section with Radio Buttons
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Appearance",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Column {
                        SettingsRadioItem(
                            title = "Light Mode",
                            selected = appearance.themeMode == ThemeMode.LIGHT,
                            onClick = { AppearanceManager.setThemeMode(ThemeMode.LIGHT) }
                        )
                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                        SettingsRadioItem(
                            title = "Dark Mode",
                            selected = appearance.themeMode == ThemeMode.DARK,
                            onClick = { AppearanceManager.setThemeMode(ThemeMode.DARK) }
                        )
                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                        SettingsRadioItem(
                            title = "System Default",
                            selected = appearance.themeMode == ThemeMode.SYSTEM,
                            onClick = { AppearanceManager.setThemeMode(ThemeMode.SYSTEM) }
                        )
                    }
                }
            }

            // Restored "Colour Theme" Section with Live Swatch Previews
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Colour Theme",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Choose your preferred brand accent palette. Changes apply immediately across all screens.",
                    color = KinetraTextMuted,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Column {
                        val palettes = AccentPalette.values()
                        palettes.forEachIndexed { index, palette ->
                            SettingsThemePaletteItem(
                                palette = palette,
                                selected = appearance.accentPalette == palette,
                                onClick = { AppearanceManager.setAccentPalette(palette) }
                            )
                            if (index < palettes.size - 1) {
                                HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                            }
                        }
                    }
                }
            }

            // Screen 9 Mockup: "App Preferences" Section (Units, Notifications, Location Services)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "App Preferences",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column {
                        // Units row: "Kilometres (km) >"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Units",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Kilometres (km)",
                                    color = KinetraTextMuted,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = KinetraTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                        // Notifications row: Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Notifications",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { notificationsEnabled = it },
                                colors = switchColors
                            )
                        }

                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                        // Location Services row: Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Location Services",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Switch(
                                checked = locationServicesEnabled,
                                onCheckedChange = { locationServicesEnabled = it },
                                colors = switchColors
                            )
                        }

                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                        // Connected Devices row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToDevices() }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Watch,
                                    contentDescription = null,
                                    tint = KinetraBurgundy,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Connected Devices",
                                    color = if (isDark) Color.White else KinetraTextBlack,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (activeDevice != null && !isPhoneFallback) (activeDevice?.name ?: "Connected") else "Phone Sensors",
                                    color = KinetraTextMuted,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = KinetraTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Smartwatch & Health Connect Section (Fastrack Volt S1 FT38136 / Google Fit)
            SmartwatchHealthConnectSection(isDark = isDark)

            // Nearby Event Alerts Preference Section
            NearbyEventPreferencesSection(isDark = isDark)

            // Audio-Assisted Coaching Section
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Audio Coaching",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column {
                        // Main Audio Coaching ON/OFF row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (audioCoachingSettings.enabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = null,
                                        tint = if (audioCoachingSettings.enabled) KinetraBurgundy else KinetraTextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Voice Updates",
                                        color = if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Spoken workout updates, pace announcements, and coaching during running, walking, and cycling.",
                                    color = KinetraTextMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            Switch(
                                checked = audioCoachingSettings.enabled,
                                onCheckedChange = { AudioCoachingManager.setEnabled(it) },
                                colors = switchColors
                            )
                        }

                        // Animated frequency selection
                        AnimatedVisibility(
                            visible = audioCoachingSettings.enabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Announcement Frequency",
                                    color = if (isDark) Color.White else KinetraTextBlack,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Distance Milestones
                                Text(
                                    text = "Distance Milestones",
                                    color = KinetraBurgundy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnnouncementFrequency.distanceOptions.forEach { freq ->
                                        val isSelected = audioCoachingSettings.frequency == freq
                                        KinetraFrequencyChip(
                                            label = freq.shortLabel,
                                            isSelected = isSelected,
                                            isDark = isDark,
                                            onClick = { AudioCoachingManager.setFrequency(freq) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Time Milestones
                                Text(
                                    text = "Time Milestones",
                                    color = KinetraBurgundy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnnouncementFrequency.timeOptions.forEach { freq ->
                                        val isSelected = audioCoachingSettings.frequency == freq
                                        KinetraFrequencyChip(
                                            label = freq.shortLabel,
                                            isSelected = isSelected,
                                            isDark = isDark,
                                            onClick = { AudioCoachingManager.setFrequency(freq) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Currently announcing: ${audioCoachingSettings.frequency.displayName}",
                                    color = KinetraTextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Screen 9 Mockup: About KINETRA and Help & Support Rows
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .border(
                        1.dp,
                        if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = if (isDark) Color.White else KinetraTextBlack,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "About KINETRA",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KinetraTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Help,
                            contentDescription = null,
                            tint = if (isDark) Color.White else KinetraTextBlack,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Help & Support",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KinetraTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Sign out button
            KinetraBurgundyButton(
                text = "Sign Out",
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun SettingsThemePaletteItem(
    palette: AccentPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = KinetraTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp)
    ) {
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
                // Color preview swatches (3 circular dots)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    palette.previewSwatches.take(3).forEach { swatchColor ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) Color(0xFF3A3D4A) else Color(0xFFDED0D4),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Column {
                    Text(
                        text = palette.displayName,
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = palette.tagline,
                        color = KinetraTextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Icon(
                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Unselected",
                tint = if (selected) KinetraBurgundy else KinetraTextMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun KinetraFrequencyChip(
    label: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSelected) {
        if (isDark) Color(0xFF380012) else Color(0xFFFFF0F4)
    } else {
        if (isDark) Color(0xFF242732) else Color(0xFFF7F8FA)
    }
    val borderColor = if (isSelected) KinetraBurgundy else Color.Transparent
    val textColor = if (isSelected) KinetraBurgundy else (if (isDark) Color(0xFFCCCCCC) else KinetraTextCharcoal)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun NearbyEventPreferencesSection(isDark: Boolean) {
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(true) }
    var radiusKm by remember { mutableStateOf(25.0) }
    var locality by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (com.kinetra.app.data.SessionManager.isAuthenticated()) {
            runCatching { com.kinetra.app.data.RetrofitClient.kinetraApi.getNotificationPreferences() }
                .getOrNull()?.body()?.preferences?.let { prefs ->
                    enabled = prefs.notify_nearby_events
                    radiusKm = prefs.nearby_event_radius_km
                    locality = prefs.locality ?: prefs.location
                }
        }
    }

    fun savePrefs(nextEnabled: Boolean, nextRadius: Double) {
        enabled = nextEnabled
        radiusKm = nextRadius
        if (com.kinetra.app.data.SessionManager.isAuthenticated()) {
            scope.launch {
                runCatching {
                    com.kinetra.app.data.RetrofitClient.kinetraApi.updateNotificationPreferences(
                        com.kinetra.app.data.UpdateNotificationPreferencesRequest(
                            notify_nearby_events = nextEnabled,
                            nearby_event_radius_km = nextRadius
                        )
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Nearby Event Alerts",
            color = if (isDark) Color.White else KinetraTextBlack,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(
                    1.dp,
                    if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notify about nearby sports events",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = locality?.let { "Saved area: $it · ${radiusKm.toInt()} km radius" }
                                ?: "Uses your saved profile location (${radiusKm.toInt()} km radius)",
                            color = KinetraTextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { savePrefs(it, radiusKm) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KinetraBurgundy
                        )
                    )
                }

                if (enabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10.0, 25.0, 50.0).forEach { r ->
                            val selected = radiusKm == r
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) KinetraBurgundy.copy(alpha = 0.14f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (selected) KinetraBurgundy else KinetraTextMuted.copy(alpha = 0.25f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { savePrefs(enabled, r) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${r.toInt()} km",
                                    color = if (selected) KinetraBurgundy else KinetraTextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Settings - Light")
@Composable
private fun SettingsScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        SettingsScreen(onBack = {}, onSignOut = {})
    }
}

@Preview(showBackground = true, name = "Settings - Dark")
@Composable
private fun SettingsScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        SettingsScreen(onBack = {}, onSignOut = {})
    }
}
