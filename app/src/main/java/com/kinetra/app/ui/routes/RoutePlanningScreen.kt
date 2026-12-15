package com.kinetra.app.ui.routes

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.route.*
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraIconButton
import com.kinetra.app.ui.theme.*
import java.util.Locale

@Composable
fun RoutePlanningScreen(
    viewModel: RoutePlannerViewModel,
    onBack: () -> Unit,
    onOpenRouteDetails: (PlannedRoute) -> Unit,
    onStartRouteWorkout: (PlannedRoute) -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val savedRoutes by viewModel.savedRoutes.collectAsState()
    val exploreRoutes by viewModel.exploreRoutes.collectAsState()
    val isDark = KinetraTheme.colors.isDark

    var activeSearchTarget by remember { mutableStateOf<MapPickTarget?>(null) }
    var showSavedDestPicker by remember { mutableStateOf(false) }
    var pendingLocationTarget by remember { mutableStateOf(MapPickTarget.START) }
    var customLoopKmText by remember { mutableStateOf("5.0") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.useCurrentLocation(context, pendingLocationTarget)
        }
    }

    fun requestCurrentLocation(target: MapPickTarget) {
        pendingLocationTarget = target
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.useCurrentLocation(context, target)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KinetraIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                        size = 40.dp
                    )
                    Column {
                        Text(
                            text = "KINETRA · ROUTE STUDIO",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Route Planning",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary Tabs: Plan Route | Explore | Saved Routes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoutePlannerTab.entries.forEach { tab ->
                    val sel = state.activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (sel) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
                            .border(
                                1.dp,
                                if (sel) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                RoundedCornerShape(50.dp)
                            )
                            .clickable { viewModel.selectTab(tab) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            color = if (sel) Color.White else if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 12.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                RouteBannerMessage(msg, isError = false) { viewModel.clearMessages() }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (state.activeTab) {
                RoutePlannerTab.PLAN -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Sport Profile Selector (Running | Walking | Cycling)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(ActivityType.RUNNING, ActivityType.WALKING, ActivityType.CYCLING).forEach { act ->
                                val sel = state.activityType == act
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
                                        .border(
                                            1.dp,
                                            if (sel) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.setActivityType(act) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = act.displayName,
                                        color = if (sel) Color.White else if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Routing profile honesty disclaimer
                        Text(
                            text = RouteSportProfile.fromActivityType(state.activityType).routingDisclaimer,
                            color = KinetraTextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )

                        // Interactive MapLibre Native Map
                        val markers = buildList {
                            state.startPoint?.let { add("start" to GpsPoint(it.latitude, it.longitude)) }
                            state.intermediateWaypoints.forEach { add("waypoint" to GpsPoint(it.latitude, it.longitude)) }
                            if (!state.isCircularMode) {
                                state.destinationPoint?.let { add("end" to GpsPoint(it.latitude, it.longitude)) }
                            }
                            state.currentUserLocation?.let { add("user" to it) }
                        }
                        val selectedPts = state.selectedCandidate?.waypoints.orEmpty()
                        val unselectedAltPts = state.candidateRoutes
                            .filterIndexed { idx, _ -> idx != state.selectedCandidateIndex }
                            .map { it.waypoints }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(18.dp))
                        ) {
                            KinetraMapLibreView(
                                modifier = Modifier.fillMaxSize(),
                                plannedPoints = selectedPts,
                                alternativeRoutesPoints = unselectedAltPts,
                                markers = markers,
                                centerHint = state.currentUserLocation ?: state.startPoint?.let { GpsPoint(it.latitude, it.longitude) },
                                onMapTap = { lat, lon -> viewModel.onMapTapped(lat, lon) },
                                onLocateClick = { requestCurrentLocation(MapPickTarget.START) }
                            )

                            if (state.mapPickTarget != MapPickTarget.NONE) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(KinetraBurgundy)
                                        .clickable { viewModel.setMapPickTarget(MapPickTarget.NONE) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = when (state.mapPickTarget) {
                                            MapPickTarget.START -> "Tap map to set Start Point (Cancel)"
                                            MapPickTarget.DESTINATION -> "Tap map to set Destination (Cancel)"
                                            MapPickTarget.WAYPOINT -> "Tap map to add Stop (Cancel)"
                                            MapPickTarget.NONE -> ""
                                        },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Point-to-Point vs Circular Loop toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModeToggleChip("One-Way (A → B)", !state.isCircularMode, isDark, Modifier.weight(1f)) {
                                viewModel.setCircularMode(false)
                            }
                            ModeToggleChip("Circular Loop", state.isCircularMode, isDark, Modifier.weight(1f)) {
                                viewModel.setCircularMode(true)
                            }
                        }

                        // Waypoints Card
                        KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                WaypointSelectorRow(
                                    label = "Start",
                                    value = state.startPoint?.name ?: "Choose starting point",
                                    dotColor = Color(0xFF2EA067),
                                    isDark = isDark,
                                    onCurrentLocation = { requestCurrentLocation(MapPickTarget.START) },
                                    onSearchClick = { activeSearchTarget = MapPickTarget.START },
                                    onMapPickClick = { viewModel.setMapPickTarget(MapPickTarget.START) }
                                )

                                if (!state.isCircularMode) {
                                    // Intermediate Stops
                                    state.intermediateWaypoints.forEachIndexed { idx, wp ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AthleticAmber))
                                                Text("Stop ${idx + 1}: ${wp.name}", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { viewModel.removeIntermediateWaypoint(idx) }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove stop", tint = KinetraTextMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "+ Add Intermediate Waypoint",
                                            color = KinetraBurgundy,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { activeSearchTarget = MapPickTarget.WAYPOINT }
                                        )
                                        IconButton(onClick = { viewModel.swapStartAndDestination() }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Filled.SwapVert, contentDescription = "Swap Start and Destination", tint = KinetraBurgundy, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    WaypointSelectorRow(
                                        label = "Destination",
                                        value = state.destinationPoint?.name ?: "Choose destination",
                                        dotColor = KinetraBurgundy,
                                        isDark = isDark,
                                        onCurrentLocation = null,
                                        onSearchClick = { activeSearchTarget = MapPickTarget.DESTINATION },
                                        onMapPickClick = { viewModel.setMapPickTarget(MapPickTarget.DESTINATION) },
                                        onSavedLocationClick = if (savedRoutes.isNotEmpty()) {
                                            { showSavedDestPicker = true }
                                        } else null
                                    )
                                } else {
                                    // Circular Target Distance Picker
                                    Text("Target Loop Distance", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(2.0, 5.0, 10.0).forEach { km ->
                                            val sel = kotlin.math.abs(state.targetDistanceKm - km) < 0.05
                                            ModeToggleChip("${km.toInt()} km", sel, isDark, Modifier.weight(1f)) {
                                                customLoopKmText = km.toString()
                                                viewModel.setTargetDistanceKm(km)
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = customLoopKmText,
                                        onValueChange = { txt ->
                                            customLoopKmText = txt
                                            txt.toDoubleOrNull()?.let { viewModel.setTargetDistanceKm(it) }
                                        },
                                        label = { Text("Custom target (km)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Text(
                                        text = "Circular distance is approximate based on real accessible streets; exact road distance is returned once calculated.",
                                        color = KinetraTextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        // Calculate Route Button
                        Button(
                            onClick = { viewModel.calculateRoutes() },
                            enabled = !state.isCalculating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isCalculating) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Calculating Route...", color = Color.White, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Filled.Directions, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Calculate ${state.activityType.displayName} Route", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Honest Configuration / Network Error Notice
                        state.calculationError?.let { err ->
                            RouteBannerMessage(err, isError = true) { viewModel.clearMessages() }
                        }

                        // Candidate & Alternative Routes Comparison (up to 3)
                        if (state.candidateRoutes.isNotEmpty()) {
                            Text(
                                text = "Route Options (${state.candidateRoutes.size})",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )

                            state.candidateRoutes.forEachIndexed { idx, route ->
                                val est = viewModel.estimateDuration(route)
                                val isSel = idx == state.selectedCandidateIndex
                                KinetraCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectCandidateRoute(idx) },
                                    borderColor = if (isSel) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = route.optionLabel,
                                                color = if (isSel) KinetraBurgundy else if (isDark) Color.White else KinetraTextBlack,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = route.formattedDistanceKm,
                                                color = KinetraBurgundy,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${est.formattedDuration} (${if (est.isPersonalized) "Your Pace" else "General Est."})",
                                                color = KinetraTextMuted,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = route.elevationGainMeters?.let { "↑ ${it.toInt()} m elev" } ?: "Elev unavailable",
                                                color = KinetraTextMuted,
                                                fontSize = 12.sp
                                            )
                                        }

                                        if (isSel) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        viewModel.inspectRoute(route)
                                                        onOpenRouteDetails(route)
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Route Details", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Button(
                                                    onClick = {
                                                        viewModel.prepareRouteForWorkout(route)
                                                        onStartRouteWorkout(route)
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Start Route", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                RoutePlannerTab.EXPLORE -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Curated starter loops for Running, Walking, and Cycling. Preview or customize routes near your position in Plan Route.",
                                color = KinetraTextMuted,
                                fontSize = 12.sp
                            )
                        }
                        items(exploreRoutes, key = { it.id }) { route ->
                            SavedOrExploreRouteCard(
                                route = route,
                                estimate = viewModel.estimateDuration(route),
                                isSavedList = false,
                                isDark = isDark,
                                onOpenDetails = {
                                    viewModel.inspectRoute(route)
                                    onOpenRouteDetails(route)
                                },
                                onStartClick = {
                                    viewModel.prepareRouteForWorkout(route)
                                    onStartRouteWorkout(route)
                                }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }

                RoutePlannerTab.SAVED -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SavedRoutesFilter.entries.forEach { f ->
                                val sel = state.savedFilter == f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(if (sel) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
                                        .border(
                                            1.dp,
                                            if (sel) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                                            RoundedCornerShape(50.dp)
                                        )
                                        .clickable { viewModel.setSavedFilter(f) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = f.title,
                                        color = if (sel) Color.White else if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 12.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val filtered = when (state.savedFilter) {
                            SavedRoutesFilter.ALL -> savedRoutes
                            SavedRoutesFilter.FAVOURITES -> savedRoutes.filter { it.isFavourite }
                            SavedRoutesFilter.RECENT -> savedRoutes.sortedByDescending { it.lastUsedAtMillis ?: it.createdAtMillis }
                        }

                        if (filtered.isEmpty()) {
                            KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Route, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(34.dp))
                                    Text("No Saved Routes", color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Plan a route and tap Save to access your private routes anytime.", color = KinetraTextMuted, fontSize = 12.sp)
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(filtered, key = { it.id }) { route ->
                                    SavedOrExploreRouteCard(
                                        route = route,
                                        estimate = viewModel.estimateDuration(route),
                                        isSavedList = true,
                                        isDark = isDark,
                                        onToggleFav = { viewModel.toggleFavourite(route.id) },
                                        onOpenDetails = {
                                            viewModel.inspectRoute(route)
                                            onOpenRouteDetails(route)
                                        },
                                        onStartClick = {
                                            viewModel.prepareRouteForWorkout(route)
                                            onStartRouteWorkout(route)
                                        }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    // Place Search Dialog
    activeSearchTarget?.let { target ->
        PlaceSearchDialog(
            query = state.searchQuery,
            results = state.searchResults,
            isSearching = state.isSearching,
            errorMessage = state.searchError,
            isDark = isDark,
            onQueryChange = { viewModel.searchPlaces(it) },
            onSelectPlace = { place ->
                viewModel.selectPlaceForTarget(place, target)
                activeSearchTarget = null
            },
            onDismiss = { activeSearchTarget = null }
        )
    }

    // Saved Route Destination Picker Dialog
    if (showSavedDestPicker) {
        Dialog(onDismissRequest = { showSavedDestPicker = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Use Saved Route Destination", color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(savedRoutes) { rt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                                    .clickable {
                                        viewModel.selectSavedLocationAsDestination(rt)
                                        showSavedDestPicker = false
                                    }
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(rt.destinationPoint?.name ?: rt.name, color = if (isDark) Color.White else KinetraTextBlack, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(rt.formattedDistanceKm, color = KinetraTextMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showSavedDestPicker = false }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                }
            }
        }
    }
}

@Composable
private fun ModeToggleChip(label: String, selected: Boolean, isDark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) KinetraBurgundy.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey,
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) KinetraBurgundy else if (isDark) Color.White else KinetraTextBlack,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WaypointSelectorRow(
    label: String,
    value: String,
    dotColor: Color,
    isDark: Boolean,
    onCurrentLocation: (() -> Unit)?,
    onSearchClick: () -> Unit,
    onMapPickClick: () -> Unit,
    onSavedLocationClick: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = KinetraTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(value, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onCurrentLocation != null) {
                ActionMiniChip("My Location", Icons.Filled.MyLocation, onCurrentLocation)
            }
            ActionMiniChip("Search Place", Icons.Filled.Search, onSearchClick)
            ActionMiniChip("Pick on Map", Icons.Filled.TouchApp, onMapPickClick)
            if (onSavedLocationClick != null) {
                ActionMiniChip("Saved Place", Icons.Filled.Bookmark, onSavedLocationClick)
            }
        }
    }
}

@Composable
private fun ActionMiniChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(KinetraBurgundy.copy(alpha = 0.12f))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = KinetraBurgundy, modifier = Modifier.size(13.dp))
        Text(text, color = KinetraBurgundy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SavedOrExploreRouteCard(
    route: PlannedRoute,
    estimate: PersonalizedDurationEstimate,
    isSavedList: Boolean,
    isDark: Boolean,
    onToggleFav: (() -> Unit)? = null,
    onOpenDetails: () -> Unit,
    onStartClick: () -> Unit
) {
    KinetraCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() },
        contentPadding = PaddingValues(15.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(route.name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${route.activityType.displayName} · ${route.formattedDistanceKm} · ${estimate.formattedDuration}", color = KinetraTextMuted, fontSize = 12.sp)
                }
                if (isSavedList && onToggleFav != null) {
                    IconButton(onClick = onToggleFav, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (route.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (route.isFavourite) KinetraBurgundy else KinetraTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenDetails, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                    Text("Details", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onStartClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Start Route", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RouteBannerMessage(text: String, isError: Boolean, onDismiss: () -> Unit) {
    val tint = if (isError) AthleticRed else AthleticGreen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = tint, modifier = Modifier.size(16.dp).clickable { onDismiss() })
    }
}

@Composable
private fun PlaceSearchDialog(
    query: String,
    results: List<GeocodedPlace>,
    isSearching: Boolean,
    errorMessage: String?,
    isDark: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectPlace: (GeocodedPlace) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Search Location", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Type street, park, landmark...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (isSearching) {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KinetraBurgundy, modifier = Modifier.size(22.dp))
                    }
                }
                errorMessage?.let { Text(it, color = KinetraTextMuted, fontSize = 12.sp) }
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(results) { place ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                                .clickable { onSelectPlace(place) }
                                .padding(10.dp)
                        ) {
                            Text(place.name, color = if (isDark) Color.White else KinetraTextBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (place.subtitle.isNotBlank()) {
                                Text(place.subtitle, color = KinetraTextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
        }
    }
}
