package com.kinetra.app.tracking.route

import android.content.Context
import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos

object RouteProgressCalculator {

    const val OFF_ROUTE_THRESHOLD_METERS = 85.0

    fun calculatePathLengthMeters(waypoints: List<GpsPoint>): Double {
        if (waypoints.size < 2) return 0.0
        var sum = 0.0
        for (i in 1 until waypoints.size) {
            sum += TrackingEngine.haversineDistanceMeters(waypoints[i - 1], waypoints[i])
        }
        return sum
    }

    fun buildLoopWaypoints(originLat: Double, originLon: Double, targetDistanceMeters: Double): List<GpsPoint> {
        val sideMeters = (targetDistanceMeters.coerceAtLeast(400.0)) / 4.0
        val latDelta = sideMeters / 111_320.0
        val cosLat = cos(Math.toRadians(originLat)).coerceAtLeast(0.1)
        val lonDelta = sideMeters / (111_320.0 * cosLat)

        return listOf(
            GpsPoint(originLat, originLon),
            GpsPoint(originLat + latDelta, originLon),
            GpsPoint(originLat + latDelta, originLon + lonDelta),
            GpsPoint(originLat, originLon + lonDelta),
            GpsPoint(originLat, originLon)
        )
    }

    fun evaluateRouteProgress(
        currentPosition: GpsPoint?,
        route: PlannedRoute?
    ): RouteFollowProgress {
        if (route == null) return RouteFollowProgress()
        if (currentPosition == null || route.waypoints.size < 2) {
            return RouteFollowProgress(
                plannedRoute = route,
                hasReliableFix = false,
                remainingRouteMeters = null
            )
        }

        val waypoints = route.waypoints
        val cumulativeDistances = DoubleArray(waypoints.size)
        var runningSum = 0.0
        cumulativeDistances[0] = 0.0
        for (i in 1 until waypoints.size) {
            runningSum += TrackingEngine.haversineDistanceMeters(waypoints[i - 1], waypoints[i])
            cumulativeDistances[i] = runningSum
        }
        val totalDist = if (route.totalDistanceMeters > 0) route.totalDistanceMeters else runningSum

        var minDistMeters = Double.MAX_VALUE
        var completedAlongPlan = 0.0
        for (i in 1 until waypoints.size) {
            val a = waypoints[i - 1]
            val b = waypoints[i]
            val kx = 111_320.0 * cos(Math.toRadians((a.latitude + b.latitude) * 0.5)).coerceAtLeast(0.1)
            val ky = 111_320.0
            val abx = (b.longitude - a.longitude) * kx
            val aby = (b.latitude - a.latitude) * ky
            val apx = (currentPosition.longitude - a.longitude) * kx
            val apy = (currentPosition.latitude - a.latitude) * ky
            val lenSq = abx * abx + aby * aby
            val t = if (lenSq > 1e-9) ((apx * abx + apy * aby) / lenSq).coerceIn(0.0, 1.0) else 0.0
            val proj = GpsPoint(
                latitude = a.latitude + t * (b.latitude - a.latitude),
                longitude = a.longitude + t * (b.longitude - a.longitude)
            )
            val d = TrackingEngine.haversineDistanceMeters(currentPosition, proj)
            if (d < minDistMeters - 1e-6) {
                minDistMeters = d
                completedAlongPlan = (cumulativeDistances[i - 1] + t * (cumulativeDistances[i] - cumulativeDistances[i - 1]))
                    .coerceIn(0.0, totalDist)
            }
        }
        val remaining = (totalDist - completedAlongPlan).coerceAtLeast(0.0)

        return RouteFollowProgress(
            plannedRoute = route,
            distanceFromRouteMeters = minDistMeters,
            completedRouteMeters = completedAlongPlan,
            remainingRouteMeters = remaining,
            isOffRoute = minDistMeters > OFF_ROUTE_THRESHOLD_METERS,
            hasReliableFix = true
        )
    }
}

/**
 * Facade delegating cleanly to [RouteRepository] for existing tracking & ViewModel consumers.
 */
object RoutePlannerManager {
    val savedRoutes: StateFlow<List<PlannedRoute>> get() = RouteRepository.savedRoutes
    val selectedRoute: StateFlow<PlannedRoute?> get() = RouteRepository.selectedRoute

    fun initialize(context: Context) = RouteRepository.initialize(context)
    fun selectRoute(route: PlannedRoute?) = RouteRepository.selectRoute(route)

    fun createAndSelectLoopRoute(
        name: String,
        activityType: ActivityType,
        distanceKm: Double,
        anchorLocation: GpsPoint?
    ): PlannedRoute = RouteRepository.createLocalLoopFallback(name, activityType, distanceKm, anchorLocation)
}
