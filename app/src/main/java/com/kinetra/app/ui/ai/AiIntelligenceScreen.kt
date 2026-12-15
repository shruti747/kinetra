package com.kinetra.app.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kinetra.app.ui.components.KinetraBadge
import com.kinetra.app.ui.components.KinetraButton
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraScreenHeader
import com.kinetra.app.ui.theme.*
import java.util.Locale

@Composable
fun AiIntelligenceScreen(
    viewModel: AiIntelligenceViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        viewModel.loadHistory()
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KinetraScreenHeader(
                title = "KINETRA AI Fitness Insights",
                subtitle = "LOCAL PYTHON ML INTELLIGENCE",
                onBack = onBack
            )

            // Cycling Demo Mode Toggle Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KinetraButton(
                    text = if (state.showCyclingDemo) "Back to Real Analysis" else "View Cycling Demo Analysis",
                    onClick = {
                        if (state.showCyclingDemo) viewModel.closeCyclingDemo()
                        else viewModel.openCyclingDemo()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Analysis Type Selector & Generate Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "comprehensive" to "Overview",
                    "weekly" to "Weekly",
                    "monthly" to "Monthly"
                ).forEach { (key, label) ->
                    val selected = state.selectedType == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BrandPrimary else CardBackground)
                            .border(
                                1.dp,
                                if (selected) BrandPrimary else CardBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.selectType(key) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) OnAccent else TextGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KinetraButton(
                    text = if (state.isGenerating) "Analyzing..." else "Generate Analysis",
                    onClick = { viewModel.generateAnalysis(forceRefresh = false) },
                    enabled = !state.isGenerating,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.generateAnalysis(forceRefresh = true) },
                    enabled = !state.isGenerating
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Force Refresh",
                        tint = BrandAccentText
                    )
                }
            }

            if (state.isGenerating || state.isLoadingHistory || state.isLoadingDemo) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = BrandPrimary
                )
            }

            state.errorMessage?.let { err ->
                KinetraCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = KinetraBurgundy,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = err,
                        color = BrandAccentText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (state.showCyclingDemo) {
                val demo = state.cyclingDemo
                if (demo != null) {
                    CyclingDemoSection(demo = demo)
                }
                Spacer(modifier = Modifier.height(16.dp))
                return@Column
            }

            val analysis = state.currentAnalysis
            if (analysis == null && !state.isGenerating && !state.isLoadingHistory) {
                KinetraCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BrandAccentText
                        )
                        Text(
                            text = "No AI analysis generated yet",
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap Generate Analysis to evaluate your real recorded activities, weekly trends, and Health Connect heart-rate summaries.",
                        color = TextGray,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            } else if (analysis != null) {
                // AI Fitness Overview
                KinetraCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = BrandPrimary.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KinetraBadge(
                            text = analysis.analysis_period.uppercase(Locale.US),
                            textColor = BrandAccentText,
                            backgroundColor = AccentTintSurface,
                            borderColor = BrandPrimary.copy(alpha = 0.25f)
                        )
                        KinetraBadge(
                            text = if (state.isCached) "CACHED · ${analysis.model_used}" else analysis.model_used,
                            textColor = TextGray,
                            backgroundColor = CardBackground,
                            borderColor = CardBorder
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    analysis.analyzed_data_summary?.let { s ->
                        Text(
                            text = String.format(
                                Locale.US,
                                "7d: %.2f km (%d sessions) · 30d: %.2f km (%d sessions)",
                                s.total_weekly_km,
                                s.weekly_activities_count,
                                s.total_monthly_km,
                                s.monthly_activities_count
                            ),
                            color = TextWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Consistency: ${s.consistency_label} · Data: ${s.data_sufficiency}",
                            color = TextGray,
                            fontSize = 12.sp
                        )
                    }
                    state.lastGeneratedAt?.let { ts ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Last generated: $ts",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                AiTextSectionCard("WEEKLY ANALYSIS", analysis.weekly_analysis)
                AiTextSectionCard("MONTHLY ANALYSIS", analysis.monthly_analysis)
                AiBulletSectionCard("PERFORMANCE IMPROVEMENTS", analysis.performance_improvements)
                AiBulletSectionCard("AREAS TO IMPROVE", analysis.areas_to_improve)
                AiBulletSectionCard("PERSONALIZED RECOMMENDATIONS", analysis.personalized_recommendations)
                AiTextSectionCard("HEART-RATE INSIGHTS (HISTORICAL)", analysis.heart_rate_insights)

                analysis.suggested_goals?.let { goals ->
                    KinetraCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = AccentTintSurface,
                        borderColor = BrandPrimary.copy(alpha = 0.25f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "SUGGESTED FITNESS GOALS",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = buildString {
                                goals.weekly_distance_km?.let { append("Weekly Target: ${String.format(Locale.US, "%.1f", it)} km\n") }
                                goals.monthly_distance_km?.let { append("Monthly Target: ${String.format(Locale.US, "%.1f", it)} km\n") }
                                goals.weekly_sessions_target?.let { append("Weekly Sessions: $it\n") }
                                if (goals.sport_focus_note.isNotBlank()) append(goals.sport_focus_note)
                            }.trim(),
                            color = TextWhite,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                if (analysis.data_limitations.isNotEmpty()) {
                    AiBulletSectionCard("DATA LIMITATIONS", analysis.data_limitations)
                }
            }

            // Previous Analysis History
            if (state.history.isNotEmpty()) {
                Text(
                    text = "Previous Analysis History",
                    color = TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                state.history.forEach { item ->
                    KinetraCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectHistoryItem(item) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.analysis_type.uppercase(Locale.US)} · ${item.analysis_period}",
                                color = BrandAccentText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.created_at,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AiTextSectionCard(title: String, body: String) {
    if (body.isBlank()) return
    KinetraCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = title,
            color = TextGray,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            color = TextWhite,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun AiBulletSectionCard(title: String, items: List<String>) {
    if (items.isEmpty()) return
    KinetraCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = title,
            color = TextGray,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { line ->
                Text(
                    text = "• $line",
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun CyclingDemoSection(demo: com.kinetra.app.community.model.CyclingDemoDto) {
    var selectedWeekIndex by remember(demo) {
        mutableStateOf((demo.weekly_breakdown.size - 1).coerceAtLeast(0))
    }

    KinetraCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = BrandPrimary,
        contentPadding = PaddingValues(16.dp)
    ) {
        KinetraBadge(text = demo.demo_title)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = demo.demo_banner,
            color = TextWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = demo.demo_disclaimer,
            color = TextGray,
            fontSize = 12.sp
        )
    }

    // A. Cycling Overview
    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Cycling Overview (Sample Data)",
            color = TextWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DemoStatItem("Total Distance", String.format(Locale.US, "%.1f km", demo.overview.total_distance_km))
            DemoStatItem("Total Rides", "${demo.overview.total_rides}")
            DemoStatItem("Avg Speed", String.format(Locale.US, "%.1f km/h", demo.overview.average_speed_kmh))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DemoStatItem("Week 4 Distance", String.format(Locale.US, "%.1f km", demo.overview.weekly_distance_km))
            DemoStatItem("Total Duration", formatDemoDuration(demo.overview.total_duration_seconds))
            DemoStatItem("Avg Pace", "${demo.overview.average_pace}/km")
        }
    }

    // B & C. Weekly & Monthly Analysis from Python Engine
    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Text(text = "Weekly Performance", color = BrandAccentText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = demo.analysis.weekly_analysis, color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Monthly Analysis", color = BrandAccentText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = demo.analysis.monthly_analysis, color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
    }

    // E. Interactive Weekly Performance Chart (Distance, Speed, Frequency)
    if (demo.weekly_breakdown.isNotEmpty()) {
        val maxDist = demo.weekly_breakdown.maxOf { it.distance_km }.coerceAtLeast(1.0)
        val selectedWeek = demo.weekly_breakdown.getOrNull(selectedWeekIndex)
        KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Weekly Cycling Progression (Tap a week)",
                color = TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                demo.weekly_breakdown.forEachIndexed { idx, w ->
                    val ratio = (w.distance_km / maxDist).toFloat().coerceIn(0.12f, 1f)
                    val isSelected = idx == selectedWeekIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedWeekIndex = idx },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.0fkm", w.distance_km),
                            color = if (isSelected) TextWhite else TextGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((72 * ratio).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (isSelected) BrandPrimary else BrandPrimary.copy(alpha = 0.45f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = w.week_label,
                            color = if (isSelected) BrandAccentText else TextGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (selectedWeek != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${selectedWeek.week_label}: ${selectedWeek.distance_km} km • ${selectedWeek.rides_count} rides • Avg ${selectedWeek.average_speed_kmh} km/h",
                    color = TextWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    // D. AI Recommendations & Techniques
    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "AI Recommendations & Suggested Goals",
            color = TextWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Weekly Target: ${demo.analysis.suggested_goals?.weekly_distance_km ?: "—"} km • ${demo.analysis.suggested_goals?.weekly_sessions_target ?: "—"} rides/week",
            color = BrandAccentText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        demo.analysis.personalized_recommendations.forEach { rec ->
            Text(text = "• $rec", color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Analysis Techniques (${demo.analysis.model_used})", color = TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        demo.analysis_techniques.forEach { tech ->
            Text(text = "• $tech", color = TextGray, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun DemoStatItem(label: String, value: String) {
    Column {
        Text(text = label, color = TextGray, fontSize = 11.sp)
        Text(text = value, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatDemoDuration(seconds: Int): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
}
