package com.kinetra.app.ui.routes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.route.*
import com.kinetra.app.ui.components.KinetraCard
import com.kinetra.app.ui.components.KinetraIconButton
import com.kinetra.app.ui.theme.*
import java.util.Locale

@Composable
fun RouteDetailsScreen(
    viewModel: RoutePlannerViewModel,
    onBack: () -> Unit,
    onStartRouteWorkout: (PlannedRoute) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val savedRoutes by viewModel.savedRoutes.collectAsState()
    val isDark = KinetraTheme.colors.isDark
    val route = state.inspectedRoute ?: savedRoutes.firstOrNull()

    var showSaveRenameDialog by remember { mutableStateOf(false) }
    var isRenameMode by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    KinetraIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                        size = 40.dp
                    )
                    Column {
                        Text(
                            text = route?.activityType?.displayName?.uppercase() ?: "ROUTE DETAILS",
                            color = BrandAccentText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = route?.name ?: "Route Unavailable",
                            color = if (isDark) Color.White else KinetraTextBlack,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                if (route != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KinetraIconButton(
                            icon = if (route.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            onClick = {
                                if (route.isSaved) viewModel.toggleFavourite(route.id)
                                else viewModel.saveRoute(route.copy(isFavourite = true))
                            },
                            contentDescription = "Favourite",
                            tint = if (route.isFavourite) KinetraBurgundy else KinetraTextMuted,
                            size = 36.dp
                        )
                        if (route.isSaved) {
                            KinetraIconButton(
                                icon = Icons.Filled.Edit,
                                onClick = {
                                    isRenameMode = true
                                    showSaveRenameDialog = true
                                },
                                contentDescription = "Rename",
                                size = 36.dp
                            )
                            KinetraIconButton(
                                icon = Icons.Filled.DeleteOutline,
                                onClick = {
                                    viewModel.deleteRoute(route.id)
                                    onBack()
                                },
                                contentDescription = "Delete",
                                tint = AthleticRed,
                                size = 36.dp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (route == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No route selected.", color = KinetraTextMuted)
                }
            } else {
                val estimate = viewModel.estimateDuration(route)
                val elevationSamples = remember(route.waypoints) {
                    RouteGeometryParser.extractElevationSamples(route.waypoints)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Interactive Route Map
                    val markers = buildList {
                        route.waypoints.firstOrNull()?.let { add("start" to it) }
                        route.intermediateWaypoints.forEach { add("waypoint" to GpsPoint(it.latitude, it.longitude)) }
                        if (!route.isCircular) {
                            route.waypoints.lastOrNull()?.let { add("end" to it) }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(18.dp))
                    ) {
                        KinetraMapLibreView(
                            modifier = Modifier.fillMaxSize(),
                            plannedPoints = route.waypoints,
                            markers = markers
                        )
                    }

                    // Alternative Route Options Strip (when viewing newly calculated alternatives)
                    if (state.candidateRoutes.size > 1 && state.candidateRoutes.any { it.id == route.id }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.candidateRoutes.forEachIndexed { idx, alt ->
                                val isSel = alt.id == route.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(if (isSel) KinetraBurgundy else if (isDark) Color(0xFF1C1E26) else Color.White)
                                        .border(1.dp, if (isSel) KinetraBurgundy else if (isDark) Color(0xFF2A2D38) else KinetraBorderPinkGrey, RoundedCornerShape(50.dp))
                                        .clickable { viewModel.selectCandidateRoute(idx) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${alt.optionLabel} (${alt.formattedDistanceKm})",
                                        color = if (isSel) Color.White else if (isDark) Color.White else KinetraTextBlack,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Core Metrics Card
                    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                RouteStat("DISTANCE", route.formattedDistanceKm, KinetraBurgundy)
                                RouteStat("EST. TIME", estimate.formattedDuration, if (isDark) Color.White else KinetraTextBlack)
                                RouteStat(
                                    "ELEV GAIN",
                                    route.elevationGainMeters?.let { "↑ ${it.toInt()} m" } ?: "Unavailable",
                                    if (isDark) Color.White else KinetraTextBlack
                                )
                            }

                            HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))

                            Text(
                                text = "Duration Basis: ${estimate.basisLabel}",
                                color = if (estimate.isPersonalized) AthleticGreen else KinetraTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Start: ${route.startPoint?.name ?: "Origin"} • Dest: ${route.destinationPoint?.name ?: "Loop"}",
                                color = KinetraTextMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = RouteSportProfile.fromActivityType(route.activityType).routingDisclaimer,
                                color = KinetraTextMuted,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    // Elevation Graph (only when genuine elevation samples exist)
                    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Elevation Profile", color = if (isDark) Color.White else KinetraTextBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (elevationSamples.size >= 2) {
                                ElevationProfileGraph(
                                    samples = elevationSamples,
                                    lineColor = KinetraBurgundy,
                                    modifier = Modifier.fillMaxWidth().height(95.dp)
                                )
                                val minEle = elevationSamples.minOf { it.elevationMeters }.toInt()
                                val maxEle = elevationSamples.maxOf { it.elevationMeters }.toInt()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Min: ${minEle}m", color = KinetraTextMuted, fontSize = 11.sp)
                                    Text("Max: ${maxEle}m", color = KinetraTextMuted, fontSize = 11.sp)
                                }
                            } else {
                                Text("Elevation data unavailable for this route.", color = KinetraTextMuted, fontSize = 12.sp)
                            }
                        }
                    }

                    // Turn-by-Turn Instructions
                    KinetraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Turn-by-Turn Directions (${route.instructions.size})",
                                color = if (isDark) Color.White else KinetraTextBlack,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (route.instructions.isEmpty()) {
                                Text("No turn-by-turn steps attached to this route.", color = KinetraTextMuted, fontSize = 12.sp)
                            } else {
                                route.instructions.forEachIndexed { i, step ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "${i + 1}. ${step.instruction}",
                                            color = if (isDark) Color.White else KinetraTextBlack,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${step.distanceMeters.toInt()} m",
                                            color = KinetraBurgundy,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (i < route.instructions.lastIndex) {
                                        HorizontalDivider(color = if (isDark) Color(0xFF242732) else Color(0xFFF9EEF1))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Bottom Action Bar: Save & Start This Route
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isRenameMode = false
                            showSaveRenameDialog = true
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (route.isSaved) "Saved" else "Save Route", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            viewModel.prepareRouteForWorkout(route)
                            onStartRouteWorkout(route)
                        },
                        modifier = Modifier.weight(1.4f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Start This Route", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showSaveRenameDialog && route != null) {
        var nameInput by remember { mutableStateOf(route.name) }
        Dialog(onDismissRequest = { showSaveRenameDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF1C1E26) else Color.White)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isRenameMode) "Rename Route" else "Save Private Route",
                        color = if (isDark) Color.White else KinetraTextBlack,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Route Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showSaveRenameDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (isRenameMode) {
                                    viewModel.renameRoute(route.id, nameInput)
                                } else {
                                    viewModel.saveRoute(route, nameInput)
                                }
                                showSaveRenameDialog = false
                            },
                            enabled = nameInput.trim().isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = KinetraBurgundy)
                        ) {
                            Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = KinetraTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ElevationProfileGraph(
    samples: List<ElevationPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (samples.size < 2) return@Canvas
        val minEle = samples.minOf { it.elevationMeters }
        val maxEle = samples.maxOf { it.elevationMeters }
        val eleSpan = (maxEle - minEle).coerceAtLeast(1f)
        val maxDist = samples.last().distanceKm.coerceAtLeast(0.01f)

        val points = samples.map { s ->
            val x = (s.distanceKm / maxDist) * size.width
            val y = size.height - ((s.elevationMeters - minEle) / eleSpan) * (size.height * 0.85f) - (size.height * 0.08f)
            Offset(x, y)
        }

        val fillPath = Path().apply {
            moveTo(points.first().x, size.height)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.3f), Color.Transparent))
        )

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
