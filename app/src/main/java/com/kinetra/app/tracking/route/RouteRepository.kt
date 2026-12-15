package com.kinetra.app.tracking.route

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.model.WorkoutSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/**
 * Unified repository managing saved user routes (local per-user persistence + private backend sync),
 * curated starter exploration routes, and personalized duration estimation from historical workouts.
 */
object RouteRepository {

    private const val PREFS_NAME = "kinetra_route_planner_prefs"
    private const val KEY_USER_ROUTES_PREFIX = "saved_routes_user_"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null
    private var activeUserId: Int = -1

    private val starterExploreRoutes = listOf(
        PlannedRoute(
            id = "explore_victoria_5k",
            name = "Victoria Park 5K Loop",
            activityType = ActivityType.RUNNING,
            waypoints = RouteProgressCalculator.buildLoopWaypoints(51.5366, -0.0390, 5000.0),
            totalDistanceMeters = 5000.0,
            estimatedDurationSeconds = 1800L,
            notes = "Pedestrian park loop. Does not guarantee dedicated track surface.",
            optionLabel = "Explore Loop",
            providerName = "KINETRA Curated Loop",
            isCircular = true
        ),
        PlannedRoute(
            id = "explore_campus_walk_3k",
            name = "Greenway 3K Walk",
            activityType = ActivityType.WALKING,
            waypoints = RouteProgressCalculator.buildLoopWaypoints(13.0250, 80.0160, 3000.0),
            totalDistanceMeters = 3000.0,
            estimatedDurationSeconds = 2250L,
            notes = "Pedestrian walking loop.",
            optionLabel = "Explore Walk",
            providerName = "KINETRA Curated Loop",
            isCircular = true
        ),
        PlannedRoute(
            id = "explore_coastal_cycle_12k",
            name = "Riverside 12K Cycling Loop",
            activityType = ActivityType.CYCLING,
            waypoints = RouteProgressCalculator.buildLoopWaypoints(51.4450, -0.2850, 12000.0),
            totalDistanceMeters = 12000.0,
            estimatedDurationSeconds = 2160L,
            notes = "Cycling circuit along wide roads.",
            optionLabel = "Explore Ride",
            providerName = "KINETRA Curated Loop",
            isCircular = true
        )
    )

    private val _savedRoutes = MutableStateFlow<List<PlannedRoute>>(emptyList())
    val savedRoutes: StateFlow<List<PlannedRoute>> = _savedRoutes.asStateFlow()

    private val _exploreRoutes = MutableStateFlow<List<PlannedRoute>>(starterExploreRoutes)
    val exploreRoutes: StateFlow<List<PlannedRoute>> = _exploreRoutes.asStateFlow()

    private val _selectedRoute = MutableStateFlow<PlannedRoute?>(null)
    val selectedRoute: StateFlow<PlannedRoute?> = _selectedRoute.asStateFlow()

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        setActiveUser(SessionManager.getCurrentUserId())
    }

    fun setActiveUser(userId: Int) {
        activeUserId = userId
        loadLocalRoutes(storageKeyForUser(userId))
    }

    fun clearActiveUserCache() {
        activeUserId = -1
        _savedRoutes.value = emptyList()
        _selectedRoute.value = null
    }

    private fun storageKeyForUser(userId: Int): String {
        return if (userId > 0) "${KEY_USER_ROUTES_PREFIX}$userId" else "${KEY_USER_ROUTES_PREFIX}guest"
    }

    private fun loadLocalRoutes(key: String) {
        val json = prefs?.getString(key, null)
        if (!json.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<PlannedRoute>>() {}.type
                val list: List<PlannedRoute> = gson.fromJson(json, type) ?: emptyList()
                _savedRoutes.value = list
                return
            } catch (_: Exception) { }
        }
        _savedRoutes.value = emptyList()
    }

    private fun persistLocalRoutes(list: List<PlannedRoute>) {
        val uid = if (activeUserId > 0) activeUserId else SessionManager.getCurrentUserId()
        _savedRoutes.value = list
        prefs?.edit()?.putString(storageKeyForUser(uid), gson.toJson(list))?.apply()
    }

    fun selectRoute(route: PlannedRoute?) {
        _selectedRoute.value = route
    }

    suspend fun saveRoute(route: PlannedRoute, customName: String? = null): PlannedRoute {
        val finalRoute = route.copy(
            name = customName?.trim()?.takeIf { it.isNotEmpty() } ?: route.name,
            isSaved = true,
            isPrivate = true,
            createdAtMillis = if (route.createdAtMillis > 0) route.createdAtMillis else System.currentTimeMillis()
        )
        val updated = listOf(finalRoute) + _savedRoutes.value.filterNot { it.id == finalRoute.id }
        persistLocalRoutes(updated)

        // Sync privately to backend if signed in
        if (SessionManager.isAuthenticated()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val start = finalRoute.startPoint ?: finalRoute.waypoints.firstOrNull()?.let {
                        RouteWaypoint("Start", it.latitude, it.longitude)
                    } ?: RouteWaypoint("Start", 0.0, 0.0)
                    val end = finalRoute.destinationPoint ?: finalRoute.waypoints.lastOrNull()?.let {
                        RouteWaypoint("Destination", it.latitude, it.longitude)
                    } ?: start

                    RetrofitClient.routeApi.syncSavedRoute(
                        SavedRouteSyncRequest(
                            action = "save",
                            client_route_id = finalRoute.id,
                            name = finalRoute.name,
                            activity_type = finalRoute.activityType.name,
                            is_circular = finalRoute.isCircular,
                            start_name = start.name,
                            start_lat = start.latitude,
                            start_lon = start.longitude,
                            destination_name = end.name,
                            destination_lat = end.latitude,
                            destination_lon = end.longitude,
                            waypoints_json = gson.toJson(finalRoute.intermediateWaypoints),
                            geometry_json = gson.toJson(finalRoute.waypoints),
                            instructions_json = gson.toJson(finalRoute.instructions),
                            distance_meters = finalRoute.totalDistanceMeters,
                            estimated_duration_seconds = finalRoute.estimatedDurationSeconds,
                            elevation_gain_meters = finalRoute.elevationGainMeters,
                            elevation_loss_meters = finalRoute.elevationLossMeters,
                            is_favourite = finalRoute.isFavourite
                        )
                    )
                }
            }
        }
        return finalRoute
    }

    suspend fun renameRoute(routeId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updated = _savedRoutes.value.map {
            if (it.id == routeId) it.copy(name = clean) else it
        }
        persistLocalRoutes(updated)
        if (_selectedRoute.value?.id == routeId) {
            _selectedRoute.value = _selectedRoute.value?.copy(name = clean)
        }
        if (SessionManager.isAuthenticated()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RetrofitClient.routeApi.syncSavedRoute(
                        SavedRouteSyncRequest(action = "rename", client_route_id = routeId, name = clean)
                    )
                }
            }
        }
    }

    suspend fun toggleFavourite(routeId: String) {
        var newFav = false
        val updated = _savedRoutes.value.map {
            if (it.id == routeId) {
                newFav = !it.isFavourite
                it.copy(isFavourite = newFav)
            } else it
        }
        persistLocalRoutes(updated)
        if (_selectedRoute.value?.id == routeId) {
            _selectedRoute.value = _selectedRoute.value?.copy(isFavourite = newFav)
        }
        if (SessionManager.isAuthenticated()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RetrofitClient.routeApi.syncSavedRoute(
                        SavedRouteSyncRequest(action = "toggle_favourite", client_route_id = routeId, is_favourite = newFav)
                    )
                }
            }
        }
    }

    suspend fun deleteRoute(routeId: String) {
        val updated = _savedRoutes.value.filterNot { it.id == routeId }
        persistLocalRoutes(updated)
        if (_selectedRoute.value?.id == routeId) {
            _selectedRoute.value = null
        }
        if (SessionManager.isAuthenticated()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RetrofitClient.routeApi.syncSavedRoute(
                        SavedRouteSyncRequest(action = "delete", client_route_id = routeId)
                    )
                }
            }
        }
    }

    suspend fun markRouteUsed(routeId: String) {
        val now = System.currentTimeMillis()
        val updated = _savedRoutes.value.map {
            if (it.id == routeId) it.copy(lastUsedAtMillis = now) else it
        }
        persistLocalRoutes(updated)
        if (SessionManager.isAuthenticated()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RetrofitClient.routeApi.syncSavedRoute(
                        SavedRouteSyncRequest(action = "mark_used", client_route_id = routeId)
                    )
                }
            }
        }
    }

    suspend fun refreshFromBackend() {
        if (!SessionManager.isAuthenticated()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val res = RetrofitClient.routeApi.getSavedRoutes()
                val body = res.body()
                if (res.isSuccessful && body != null && body.success) {
                    val serverMapped = body.routes.mapNotNull { dto ->
                        val geomType = object : TypeToken<List<GpsPoint>>() {}.type
                        val instrType = object : TypeToken<List<RouteInstruction>>() {}.type
                        val wpType = object : TypeToken<List<RouteWaypoint>>() {}.type
                        val points: List<GpsPoint> = runCatching { gson.fromJson<List<GpsPoint>>(dto.geometry_json, geomType) }.getOrNull() ?: return@mapNotNull null
                        val instr: List<RouteInstruction> = dto.instructions_json?.let { runCatching { gson.fromJson<List<RouteInstruction>>(it, instrType) }.getOrNull() } ?: emptyList()
                        val wps: List<RouteWaypoint> = dto.waypoints_json?.let { runCatching { gson.fromJson<List<RouteWaypoint>>(it, wpType) }.getOrNull() } ?: emptyList()
                        PlannedRoute(
                            id = dto.client_route_id,
                            name = dto.name,
                            activityType = runCatching { ActivityType.valueOf(dto.activity_type) }.getOrDefault(ActivityType.RUNNING),
                            waypoints = points,
                            totalDistanceMeters = dto.distance_meters,
                            estimatedDurationSeconds = dto.estimated_duration_seconds,
                            elevationGainMeters = dto.elevation_gain_meters,
                            elevationLossMeters = dto.elevation_loss_meters,
                            startPoint = RouteWaypoint(dto.start_name, dto.start_lat, dto.start_lon),
                            destinationPoint = RouteWaypoint(dto.destination_name, dto.destination_lat, dto.destination_lon),
                            intermediateWaypoints = wps,
                            instructions = instr,
                            isCircular = dto.is_circular,
                            isFavourite = dto.is_favourite,
                            isSaved = true,
                            isPrivate = true
                        )
                    }
                    // Merge server routes + any unsynced local routes cleanly
                    val existingLocalOnly = _savedRoutes.value.filter { local -> serverMapped.none { it.id == local.id } }
                    persistLocalRoutes(serverMapped + existingLocalOnly)
                }
            }
        }
    }

    /**
     * Estimates route duration using the athlete's real workout pace/speed when >= 2 valid sessions exist;
     * otherwise returns the provider's clearly labelled general estimate.
     */
    fun estimateDurationForUser(route: PlannedRoute, workouts: List<WorkoutSession>): PersonalizedDurationEstimate {
        val matching = workouts.filter {
            it.activityType == route.activityType &&
                it.sourceType != "manual" &&
                it.durationSeconds >= 120 &&
                it.distanceMeters >= 300.0
        }

        if (matching.size >= 2 && route.totalDistanceMeters > 0) {
            val totalDist = matching.sumOf { it.distanceMeters }
            val totalSec = matching.sumOf { it.durationSeconds }
            val avgSpeedMps = totalDist / totalSec.toDouble()
            if (avgSpeedMps in 0.5..18.0) {
                val estSec = (route.totalDistanceMeters / avgSpeedMps).toLong()
                val paceSecKm = TrackingEngine.calculatePaceSecondsPerKm(totalDist, totalSec)
                val basis = if (route.activityType == ActivityType.CYCLING) {
                    String.format(Locale.US, "Based on your %.1f km/h cycling avg", avgSpeedMps * 3.6)
                } else {
                    String.format(Locale.US, "Based on your %d'%02d\" /km avg", (paceSecKm / 60).toInt(), (paceSecKm % 60).toInt())
                }
                return PersonalizedDurationEstimate(
                    durationSeconds = estSec,
                    isPersonalized = true,
                    basisLabel = basis
                )
            }
        }

        val fallbackDuration = if (route.estimatedDurationSeconds > 0L) {
            route.estimatedDurationSeconds
        } else {
            val defaultSpeedMps = when (route.activityType) {
                ActivityType.CYCLING -> 5.5 // ~20 km/h
                ActivityType.WALKING -> 1.35 // ~4.8 km/h
                else -> 2.75 // ~10 km/h
            }
            (route.totalDistanceMeters / defaultSpeedMps).toLong()
        }

        return PersonalizedDurationEstimate(
            durationSeconds = fallbackDuration,
            isPersonalized = false,
            basisLabel = "General ${route.activityType.displayName.lowercase(Locale.US)} estimate"
        )
    }

    /**
     * Pure testing/helper support for creating a quick custom loop locally.
     */
    fun createLocalLoopFallback(
        name: String,
        activityType: ActivityType,
        distanceKm: Double,
        anchor: GpsPoint?
    ): PlannedRoute {
        val lat = anchor?.latitude ?: 13.0250
        val lon = anchor?.longitude ?: 80.0160
        val targetMeters = (distanceKm.coerceIn(0.4, 150.0)) * 1000.0
        val waypoints = RouteProgressCalculator.buildLoopWaypoints(lat, lon, targetMeters)
        val actualMeters = RouteProgressCalculator.calculatePathLengthMeters(waypoints)
        val route = PlannedRoute(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "${String.format(Locale.US, "%.1f", distanceKm)} km Planned Loop" },
            activityType = activityType,
            waypoints = waypoints,
            totalDistanceMeters = actualMeters,
            isCustom = true,
            isCircular = true,
            isSaved = true
        )
        persistLocalRoutes(listOf(route) + _savedRoutes.value)
        _selectedRoute.value = route
        return route
    }
}
