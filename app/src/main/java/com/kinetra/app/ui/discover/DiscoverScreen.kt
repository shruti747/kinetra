package com.kinetra.app.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Search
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
import com.kinetra.app.ui.components.SportsEventListItem
import com.kinetra.app.ui.theme.*

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onEventClick: (EventItem) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val categories = listOf("All", "Running", "Cycling", "Others")
    var selectedCategory by remember { mutableStateOf("All") }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen 8 Mockup Top Bar: Calendar icon + "Sports Events"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = "Events",
                    tint = KinetraBurgundy,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Sports Events",
                    color = if (isDark) Color.White else KinetraTextBlack,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Screen 8 Mockup: Search Bar "Search events..."
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Search events...",
                        color = KinetraTextMuted,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = KinetraTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KinetraBurgundy,
                    unfocusedBorderColor = if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                    focusedTextColor = if (isDark) Color.White else KinetraTextBlack,
                    unfocusedTextColor = if (isDark) Color.White else KinetraTextBlack,
                    focusedContainerColor = if (isDark) Color(0xFF1C1E26) else Color.White,
                    unfocusedContainerColor = if (isDark) Color(0xFF1C1E26) else Color.White,
                    cursorColor = KinetraBurgundy
                ),
                singleLine = true
            )

            // Screen 8 Mockup: Category filter chips (All, Running, Cycling, Others)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                if (isSelected) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                shape = RoundedCornerShape(50.dp)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category,
                            color = if (isSelected) Color.White else if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Screen 8 Mockup: Event Cards List
            val filteredEvents = state.events.filter { event ->
                val matchesCategory = selectedCategory == "All" ||
                    event.category.contains(selectedCategory, ignoreCase = true) ||
                    (selectedCategory == "Others" && !event.category.contains("Running", true) && !event.category.contains("Cycling", true))
                val matchesQuery = event.title.contains(state.searchQuery, ignoreCase = true) ||
                    event.location.contains(state.searchQuery, ignoreCase = true)
                matchesCategory && matchesQuery
            }

            if (filteredEvents.isEmpty()) {
                // Mockup default fallback items for City Marathon 2026 & Fitness Expo Run
                SportsEventListItem(
                    title = "City Marathon 2026",
                    dateTime = "Dec 14, 2026 • 7:00 AM",
                    venue = "New Delhi",
                    onRegisterClick = {
                        val first = state.events.firstOrNull() ?: EventItem(
                            title = "City Marathon 2026",
                            category = "Marathon",
                            date = "Dec 14, 2026 · 7:00 AM",
                            distance = "42.2 km",
                            fee = "₹1,200",
                            location = "New Delhi"
                        )
                        onEventClick(first)
                    }
                )

                SportsEventListItem(
                    title = "Fitness Expo Run",
                    dateTime = "Jan 18, 2026 • 6:30 AM",
                    venue = "Bangalore",
                    onRegisterClick = {
                        val event = state.events.getOrNull(1) ?: EventItem(
                            title = "Fitness Expo Run",
                            category = "Running",
                            date = "Jan 18, 2026 · 6:30 AM",
                            distance = "10 km",
                            fee = "₹650",
                            location = "Bangalore"
                        )
                        onEventClick(event)
                    }
                )
            } else {
                filteredEvents.forEach { event ->
                    SportsEventListItem(
                        title = event.title,
                        dateTime = "${event.date} • ${event.distance}",
                        venue = event.location,
                        onRegisterClick = { onEventClick(event) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Preview(showBackground = true, name = "Sports Events - Light")
@Composable
private fun DiscoverScreenLightPreview() {
    KinetraTheme(overrideSettings = AppearanceSettings(themeMode = ThemeMode.LIGHT)) {
        DiscoverScreen(viewModel = DiscoverViewModel(), onEventClick = {})
    }
}
