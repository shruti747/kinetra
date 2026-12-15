package com.kinetra.app.ui.race

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.KinetraBadge
import com.kinetra.app.ui.components.KinetraButton
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraScreenHeader
import com.kinetra.app.ui.theme.*

@Composable
fun RaceDayScreen(
    viewModel: RaceViewModel,
    onRegisterClick: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val statusBadge = when {
                state.isRegistered -> "REGISTERED"
                state.status == "cancelled" -> "CANCELLED"
                state.status == "closed" -> "REGISTRATION CLOSED"
                state.status == "draft" -> "UNPUBLISHED"
                else -> "ENTRIES OPEN"
            }

            KinetraScreenHeader(
                title = state.raceTitle,
                subtitle = "${state.sport} · $statusBadge",
                onBack = onBack
            )

            if (state.isLoadingEvent) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = BrandPrimary
                )
            }

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    color = KinetraBurgundy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            KinetraCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(20.dp)
            ) {
                KinetraBadge(
                    text = state.raceDate,
                    textColor = BrandAccentText,
                    backgroundColor = AccentTintSurface,
                    borderColor = BrandPrimary.copy(alpha = 0.25f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.location,
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.description,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = CardBorderSubtle)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Distance", color = TextGray, fontSize = 13.sp)
                    Text(text = state.distance, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Entry Fee", color = TextGray, fontSize = 13.sp)
                    Text(text = state.fee, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            when {
                state.isRegistered -> {
                    KinetraButton(
                        text = "Already Registered (${state.registrationReference})",
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                state.status != "published" -> {
                    KinetraButton(
                        text = if (state.status == "cancelled") "Event Cancelled" else "Registration Closed",
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    KinetraButton(
                        text = "Register Now · ${state.fee}",
                        onClick = onRegisterClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
