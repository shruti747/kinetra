package com.kinetra.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.*
import com.kinetra.app.ui.theme.*

@Composable
fun SignInScreen(
    viewModel: AuthViewModel,
    onSignInSuccess: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    SignInScreenContent(
        state = state,
        onEmailChange = { viewModel.updateEmail(it) },
        onPasswordChange = { viewModel.updatePassword(it) },
        onSignInClick = { viewModel.login(context = context, onSuccess = onSignInSuccess) },
        onForgotPasswordClick = onForgotPasswordClick,
        onCreateAccountClick = onCreateAccountClick,
        onBack = onBack
    )
}

@Composable
internal fun SignInScreenContent(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignInClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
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
                .verticalScroll(scrollState)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Screen 2 Mockup: Large Burgundy K Logo Emblem + Wordmark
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

                Spacer(modifier = Modifier.height(28.dp))

                // Welcome Back! Heading & Subtitle
                Text(
                    text = "Welcome Back!",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Sign in to continue your journey",
                    color = KinetraTextMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Email Address field
                KinetraTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    label = "",
                    placeholder = "Email Address",
                    leadingIcon = Icons.Filled.Email,
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Password field
                KinetraTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    label = "",
                    placeholder = "Password",
                    leadingIcon = Icons.Filled.Lock,
                    isPassword = true,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Forgot Password link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Forgot Password?",
                        color = KinetraBurgundy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onForgotPasswordClick() }
                    )
                }

                if (state.errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = state.errorMessage.orEmpty(),
                        color = AthleticRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Full-width burgundy "Sign In" button
                KinetraBurgundyButton(
                    text = "Sign In",
                    onClick = onSignInClick,
                    enabled = !state.isLoading,
                    isLoading = state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // "or continue with" divider
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                Spacer(modifier = Modifier.height(18.dp))

                // Google and Apple social pill buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    KinetraSocialPillButton(
                        onClick = onSignInClick,
                        isGoogle = true,
                        modifier = Modifier.weight(1f)
                    )
                    KinetraSocialPillButton(
                        onClick = onSignInClick,
                        isGoogle = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom link: Don't have an account? Sign Up
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp),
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

@Preview(showBackground = true, name = "Login Screen - Light")
@Composable
private fun SignInScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        SignInScreenContent(
            state = AuthUiState(email = "alex.morgan@kinetra.app", password = "••••••••"),
            onEmailChange = {},
            onPasswordChange = {},
            onSignInClick = {},
            onForgotPasswordClick = {},
            onCreateAccountClick = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, name = "Login Screen - Dark")
@Composable
private fun SignInScreenDarkPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.DARK)) {
        SignInScreenContent(
            state = AuthUiState(email = "alex.morgan@kinetra.app", password = "••••••••"),
            onEmailChange = {},
            onPasswordChange = {},
            onSignInClick = {},
            onForgotPasswordClick = {},
            onCreateAccountClick = {},
            onBack = {}
        )
    }
}
