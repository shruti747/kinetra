package com.kinetra.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.kinetra.app.ui.components.KinetraBurgundyButton
import com.kinetra.app.ui.components.SettingsRadioItem
import com.kinetra.app.ui.theme.*

@Composable
fun SettingsScreen(onBack: () -> Unit, onSignOut: () -> Unit) {
    val scrollState = rememberScrollState()
    val appearance by AppearanceManager.settings.collectAsState()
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
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F1015) else KinetraBlushWhite)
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
