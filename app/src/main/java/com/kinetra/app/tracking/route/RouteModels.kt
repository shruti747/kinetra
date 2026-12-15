package com.kinetra.app.tracking.route

import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import java.util.Locale

/**
 * Configurable MapLibre vector style & attribution endpoints.
 * Keeps map provider swappable from one central place.
 */
object MapStyleConfig {
    var lightStyleUrl: String = "https://tiles.openfreemap.org/styles/liberty"
    var darkStyleUrl: String = "https://tiles.openfreemap.org/styles/dark"
    const val ATTRIBUTION_TEXT = "© OpenStreetMap contributors · OpenFreeMap"

    fun styleForTheme(isDark: Boolean): String = if (isDark) darkStyleUrl else lightStyleUrl
}

enum class RouteSportProfile(
    val activityType: ActivityType,
    val orsProfile: String,
    val routingDisclaimer: String
) {
    RUNNING(
        activityType = ActivityType.RUNNING,
        orsProfile = "foot-walking",
        routingDisclaimer = "Uses pedestrian-accessible routing (foot-walking). It does not guarantee dedicated running trails or track surfaces."
    ),
    WALKING(
        activityType = ActivityType.WALKING,
        orsProfile = "foot-walking",
        routingDisclaimer = "Uses pedestrian-accessible walking paths and sidewalks (foot-walking)."
    ),
    CYCLING(
        activityType = ActivityType.CYCLING,
        orsProfile = "cycling-regular",
        routingDisclaimer = "Uses cycling-specific road and bike path routing (cycling-regular)."
    );

    companion object {
        fun fromActivityType(type: ActivityType): RouteSportProfile = when (type) {
            ActivityType.CYCLING -> CYCLING
            ActivityType.WALKING -> WALKING
            else -> RUNNING
        }
    }
}

data class RouteWaypoint(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val subtitle: String = ""
)

data class RouteInstruction(
    val instruction: String,
    val streetName: String = "",
    val distanceMeters: Double = 0.0,
    val durationSeconds: Int = 0,
    val type: Int = 0,
    val waypointIndex: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class GeocodedPlace(
    val name: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val type: String = "place"
)

data class PersonalizedDurationEstimate(
    val durationSeconds: Long,
    val isPersonalized: Boolean,
    val basisLabel: String
) {
    val formattedDuration: String
        get() {
            val h = durationSeconds / 3600
            val m = (durationSeconds % 3600) / 60
            return if (h > 0) "${h}h ${m}m" else "${m.coerceAtLeast(1)} min"
        }
}

data class PlannedRoute(
    val id: String,
    val name: String,
    val activityType: ActivityType,
    val waypoints: List<GpsPoint>,
    val totalDistanceMeters: Double,
    val notes: String = "",
    val isCustom: Boolean = false,
    val estimatedDurationSeconds: Long = 0L,
    val elevationGainMeters: Double? = null,
    val elevationLossMeters: Double? = null,
    val startPoint: RouteWaypoint? = null,
    val destinationPoint: RouteWaypoint? = null,
    val intermediateWaypoints: List<RouteWaypoint> = emptyList(),
    val instructions: List<RouteInstruction> = emptyList(),
    val optionLabel: String = "Recommended Route",
    val providerName: String = "OpenRouteService",
    val isCircular: Boolean = false,
    val isFavourite: Boolean = false,
    val isPrivate: Boolean = true,
    val isSaved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastUsedAtMillis: Long? = null
) {
    val formattedDistanceKm: String
        get() = String.format(Locale.US, "%.2f km", totalDistanceMeters / 1000.0)
}

data class RouteFollowProgress(
    val plannedRoute: PlannedRoute? = null,
    val distanceFromRouteMeters: Double? = null,
    val completedRouteMeters: Double? = null,
    val remainingRouteMeters: Double? = null,
    val isOffRoute: Boolean = false,
    val hasReliableFix: Boolean = false,
    val nextInstructionText: String? = null,
    val distanceToNextTurnMeters: Double? = null,
    val currentInstructionIndex: Int = 0
)

data class ElevationPoint(
    val distanceKm: Float,
    val elevationMeters: Float
)

/**
 * Exceptions raised cleanly when ORS server credentials are unconfigured or network fails.
 */
class RoutingConfigurationException(
    val code: String,
    override val message: String
) : IllegalStateException(message)
