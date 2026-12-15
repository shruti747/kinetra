package com.kinetra.app.tracking.route

import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.model.GpsPoint

/**
 * Stateful turn-by-turn instruction progression & GPS-accuracy-aware off-route detector.
 *
 * Design guarantees:
 * - Debounces off-route alerts using consecutive fix count + GPS accuracy compensation.
 * - Prevents duplicate turn announcements and respects cooldowns.
 * - Never halts or corrupts actual GPS recording when the athlete diverges from a route.
 */
class RouteNavigationTracker {

    companion object {
        const val REQUIRED_CONSECUTIVE_OFF_ROUTE_FIXES = 3
        const val OFF_ROUTE_ALERT_COOLDOWN_MS = 60_000L
        const val TURN_APPROACH_METERS = 85.0
        const val TURN_ARRIVAL_METERS = 25.0
    }

    private var consecutiveOffRouteFixes = 0
    private var lastOffRouteAlertTimeMillis = 0L
    private var currentInstructionIndex = 0
    private var lastAnnouncedApproachIndex = -1
    private var lastAnnouncedArrivalIndex = -1
    private var activeRouteId: String? = null

    data class NavigationTickResult(
        val progress: RouteFollowProgress,
        val spokenCue: String? = null,
        val shouldShowOffRouteBanner: Boolean = false
    )

    fun reset(route: PlannedRoute?) {
        activeRouteId = route?.id
        consecutiveOffRouteFixes = 0
        lastOffRouteAlertTimeMillis = 0L
        currentInstructionIndex = 0
        lastAnnouncedApproachIndex = -1
        lastAnnouncedArrivalIndex = -1
    }

    fun evaluateFix(
        currentPosition: GpsPoint?,
        accuracyMeters: Float?,
        route: PlannedRoute?,
        nowMillis: Long = System.currentTimeMillis()
    ): NavigationTickResult {
        if (route == null) {
            return NavigationTickResult(RouteFollowProgress())
        }
        if (route.id != activeRouteId) {
            reset(route)
        }

        val baseProgress = RouteProgressCalculator.evaluateRouteProgress(currentPosition, route)
        if (!baseProgress.hasReliableFix || currentPosition == null) {
            return NavigationTickResult(baseProgress)
        }

        // 1. Accuracy-compensated Off-Route Debounce
        val threshold = RouteGeometryParser.computeEffectiveOffRouteThresholdMeters(accuracyMeters)
        val distanceAway = baseProgress.distanceFromRouteMeters ?: 0.0
        val isSingleFixOffRoute = distanceAway > threshold

        if (isSingleFixOffRoute) {
            consecutiveOffRouteFixes++
        } else {
            consecutiveOffRouteFixes = 0
        }

        val confirmedOffRoute = consecutiveOffRouteFixes >= REQUIRED_CONSECUTIVE_OFF_ROUTE_FIXES
        var spokenCue: String? = null
        var triggerOffRouteAlert = false

        if (confirmedOffRoute && (nowMillis - lastOffRouteAlertTimeMillis) >= OFF_ROUTE_ALERT_COOLDOWN_MS) {
            lastOffRouteAlertTimeMillis = nowMillis
            triggerOffRouteAlert = true
            spokenCue = "You are off the planned route. Continue your workout or tap recalculate."
        }

        // 2. Turn-by-turn Instruction Progression
        val instructions = route.instructions
        var nextInstructionText: String? = null
        var distToNextTurn: Double? = null

        if (instructions.isNotEmpty() && currentInstructionIndex < instructions.size) {
            // Advance safely if we already passed a step coordinate within arrival threshold
            while (currentInstructionIndex < instructions.size) {
                val step = instructions[currentInstructionIndex]
                val stepPt = if (step.latitude != null && step.longitude != null) {
                    GpsPoint(step.latitude, step.longitude)
                } else {
                    route.waypoints.getOrNull(step.waypointIndex)
                }

                if (stepPt == null) break

                val d = TrackingEngine.haversineDistanceMeters(currentPosition, stepPt)
                if (d <= TURN_ARRIVAL_METERS && currentInstructionIndex < instructions.lastIndex) {
                    if (lastAnnouncedArrivalIndex < currentInstructionIndex) {
                        lastAnnouncedArrivalIndex = currentInstructionIndex
                        if (spokenCue == null && step.instruction.isNotBlank()) {
                            spokenCue = step.instruction
                        }
                    }
                    currentInstructionIndex++
                } else {
                    distToNextTurn = d
                    nextInstructionText = step.instruction
                    if (!confirmedOffRoute &&
                        d <= TURN_APPROACH_METERS &&
                        d > TURN_ARRIVAL_METERS &&
                        lastAnnouncedApproachIndex < currentInstructionIndex &&
                        step.instruction.isNotBlank()
                    ) {
                        lastAnnouncedApproachIndex = currentInstructionIndex
                        if (spokenCue == null) {
                            val roundedDist = ((d / 10.0).toInt() * 10).coerceAtLeast(20)
                            spokenCue = "In $roundedDist metres, ${step.instruction.replaceFirstChar { it.lowercase() }}"
                        }
                    }
                    break
                }
            }
        }

        val updatedProgress = baseProgress.copy(
            isOffRoute = confirmedOffRoute,
            nextInstructionText = nextInstructionText,
            distanceToNextTurnMeters = distToNextTurn,
            currentInstructionIndex = currentInstructionIndex
        )

        return NavigationTickResult(
            progress = updatedProgress,
            spokenCue = spokenCue,
            shouldShowOffRouteBanner = confirmedOffRoute || triggerOffRouteAlert
        )
    }
}
