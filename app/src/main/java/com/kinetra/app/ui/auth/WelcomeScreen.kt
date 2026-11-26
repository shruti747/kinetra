package com.kinetra.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.KinetraBurgundyButton
import com.kinetra.app.ui.components.KinetraLogoMark
import com.kinetra.app.ui.components.KinetraSocialPillButton
import com.kinetra.app.ui.theme.*

@Composable
fun WelcomeScreen(
    onCreateAccountClick: () -> Unit,
    onSignInClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onDemoSkip: () -> Unit
) {
    val isDark = KinetraTheme.colors.isDark

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F1015) else KinetraBlushWhite)
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Centered large Burgundy K Logo Emblem + Wordmark
                KinetraLogoMark(
                    size = 76.dp,
                    tint = KinetraBurgundy
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "KINETRA",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Welcome Back!",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Sign in to continue your journey",
                    color = KinetraTextMuted,
                    fontSize = 13.sp
                )
            }

            // Actions & Social Sign-In
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                KinetraBurgundyButton(
                    text = "Sign In",
                    onClick = onSignInClick,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onCreateAccountClick,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF1C1E26) else Color.White,
                        contentColor = if (isDark) Color.White else KinetraTextBlack
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Create an account",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey
                    )
                    Text(
                        text = "or continue with",
                        color = KinetraTextMuted,
                        fontSize = 12.sp
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    KinetraSocialPillButton(
                        onClick = onGoogleSignInClick,
                        isGoogle = true,
                        modifier = Modifier.weight(1f)
                    )
                    KinetraSocialPillButton(
                        onClick = onSignInClick,
                        isGoogle = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Don't have an account? ",
                        color = KinetraTextMuted,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Sign Up",
                        color = KinetraBurgundy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onCreateAccountClick() }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Welcome - Light")
@Composable
private fun WelcomeScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        WelcomeScreen({}, {}, {}, {})
    }
}

@Preview(showBackground = true, name = "Welcome - Dark")
@Composable
private fun WelcomeScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        WelcomeScreen({}, {}, {}, {})
    }
}
