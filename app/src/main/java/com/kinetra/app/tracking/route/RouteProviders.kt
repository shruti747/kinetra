package com.kinetra.app.tracking.route

import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

interface RouteProvider {
    val providerName: String

    suspend fun calculatePointToPointRoutes(
        activityType: ActivityType,
        start: RouteWaypoint,
        destination: RouteWaypoint,
        intermediates: List<RouteWaypoint> = emptyList()
    ): Result<List<PlannedRoute>>

    suspend fun calculateCircularRoute(
        activityType: ActivityType,
        start: RouteWaypoint,
        targetDistanceMeters: Int,
        seed: Int = (1..9999).random()
    ): Result<List<PlannedRoute>>
}

interface GeocodingProvider {
    val providerName: String

    suspend fun searchPlaces(
        query: String,
        biasLat: Double? = null,
        biasLon: Double? = null
    ): Result<List<GeocodedPlace>>
}

/**
 * OpenRouteService Directions v2 provider communicated securely through the KINETRA PHP backend proxy.
 * Never embeds or receives secret ORS API keys in Android client code.
 */
class OpenRouteServiceProvider : RouteProvider {

    override val providerName: String = "OpenRouteService"

    override suspend fun calculatePointToPointRoutes(
        activityType: ActivityType,
        start: RouteWaypoint,
        destination: RouteWaypoint,
        intermediates: List<RouteWaypoint>
    ): Result<List<PlannedRoute>> = withContext(Dispatchers.IO) {
        if (!SessionManager.isAuthenticated()) {
            return@withContext Result.failure(IllegalStateException("Please sign in to calculate routes."))
        }
        val allWaypoints = buildList {
            add(listOf(start.longitude, start.latitude))
            intermediates.forEach { add(listOf(it.longitude, it.latitude)) }
            add(listOf(destination.longitude, destination.latitude))
        }

        try {
            val response = RetrofitClient.routeApi.getDirections(
                DirectionsProxyRequest(
                    activity_type = activityType.name,
                    mode = "point_to_point",
                    coordinates = allWaypoints
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.routes.isNotEmpty()) {
                val mapped = body.routes.map { opt ->
                    mapOptionToPlannedRoute(
                        option = opt,
                        activityType = activityType,
                        start = start,
                        destination = destination,
                        intermediates = intermediates,
                        isCircular = false
                    )
                }
                Result.success(mapped)
            } else {
                val errJson = response.errorBody()?.string()
                val parsed = errJson?.let { runCatching { JSONObject(it) }.getOrNull() }
                val code = body?.code ?: parsed?.optString("code") ?: "ROUTING_ERROR"
                val msg = body?.message ?: parsed?.optString("message") ?: "Unable to calculate route (${response.code()})."
                Result.failure(RoutingConfigurationException(code, msg))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network error contacting routing service."))
        }
    }

    override suspend fun calculateCircularRoute(
        activityType: ActivityType,
        start: RouteWaypoint,
        targetDistanceMeters: Int,
        seed: Int
    ): Result<List<PlannedRoute>> = withContext(Dispatchers.IO) {
        if (!SessionManager.isAuthenticated()) {
            return@withContext Result.failure(IllegalStateException("Please sign in to generate circular routes."))
        }
        try {
            val response = RetrofitClient.routeApi.getDirections(
                DirectionsProxyRequest(
                    activity_type = activityType.name,
                    mode = "round_trip",
                    coordinates = listOf(listOf(start.longitude, start.latitude)),
                    target_distance_meters = targetDistanceMeters,
                    seed = seed
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.routes.isNotEmpty()) {
                val mapped = body.routes.map { opt ->
                    mapOptionToPlannedRoute(
                        option = opt,
                        activityType = activityType,
                        start = start,
                        destination = start.copy(name = "${start.name} (Loop Return)"),
                        intermediates = emptyList(),
                        isCircular = true
                    )
                }
                Result.success(mapped)
            } else {
                val errJson = response.errorBody()?.string()
                val parsed = errJson?.let { runCatching { JSONObject(it) }.getOrNull() }
                val code = body?.code ?: parsed?.optString("code") ?: "ROUTING_ERROR"
                val msg = body?.message ?: parsed?.optString("message") ?: "Unable to generate circular route."
                Result.failure(RoutingConfigurationException(code, msg))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Network error contacting routing service."))
        }
    }

    private fun mapOptionToPlannedRoute(
        option: RouteOptionDto,
        activityType: ActivityType,
        start: RouteWaypoint,
        destination: RouteWaypoint,
        intermediates: List<RouteWaypoint>,
        isCircular: Boolean
    ): PlannedRoute {
        val points = option.points.map { coord ->
            GpsPoint(
                latitude = coord.lat,
                longitude = coord.lon,
                altitude = coord.ele ?: 0.0,
                hasAltitude = coord.ele != null
            )
        }
        val instructions = option.instructions.map { ins ->
            RouteInstruction(
                instruction = ins.instruction,
                streetName = ins.name,
                distanceMeters = ins.distance_meters,
                durationSeconds = ins.duration_seconds,
                type = ins.type,
                waypointIndex = ins.waypoint_index,
                latitude = ins.lat,
                longitude = ins.lon
            )
        }
        val distKm = option.distance_meters / 1000.0
        val defaultName = if (isCircular) {
            "${activityType.displayName} Loop · ${String.format(Locale.US, "%.1f", distKm)} km"
        } else {
            "${start.name} → ${destination.name}"
        }

        return PlannedRoute(
            id = "rt_${UUID.randomUUID().toString().take(8)}",
            name = defaultName,
            activityType = activityType,
            waypoints = points,
            totalDistanceMeters = option.distance_meters,
            notes = RouteSportProfile.fromActivityType(activityType).routingDisclaimer,
            isCustom = true,
            estimatedDurationSeconds = option.duration_seconds.toLong(),
            elevationGainMeters = option.ascent_meters,
            elevationLossMeters = option.descent_meters,
            startPoint = start,
            destinationPoint = destination,
            intermediateWaypoints = intermediates,
            instructions = instructions,
            optionLabel = option.option_label,
            providerName = providerName,
            isCircular = isCircular
        )
    }
}

/**
 * Separated geocoding provider backed by Komoot Photon via KINETRA PHP backend proxy.
 */
class PhotonGeocodingProvider : GeocodingProvider {

    override val providerName: String = "Photon OpenStreetMap Geocoder"

    override suspend fun searchPlaces(
        query: String,
        biasLat: Double?,
        biasLon: Double?
    ): Result<List<GeocodedPlace>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) {
            return@withContext Result.success(emptyList())
        }
        if (!SessionManager.isAuthenticated()) {
            return@withContext Result.failure(IllegalStateException("Please sign in to search places."))
        }
        try {
            val response = RetrofitClient.routeApi.searchPlaces(
                query = clean,
                lat = biasLat,
                lon = biasLon,
                limit = 6
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                Result.success(body.places.map {
                    GeocodedPlace(
                        name = it.name,
                        subtitle = it.subtitle,
                        latitude = it.latitude,
                        longitude = it.longitude,
                        type = it.type
                    )
                })
            } else {
                val errText = response.errorBody()?.string()?.let {
                    runCatching { JSONObject(it).optString("message") }.getOrNull()
                }
                Result.failure(IllegalStateException(errText ?: body?.message ?: "Place search unavailable."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to search places offline."))
        }
    }
}
