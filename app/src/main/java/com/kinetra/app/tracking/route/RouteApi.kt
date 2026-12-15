package com.kinetra.app.tracking.route

import com.kinetra.app.data.BaseResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class DirectionsProxyRequest(
    val activity_type: String,
    val mode: String, // point_to_point | round_trip
    val coordinates: List<List<Double>>, // [[lon, lat], ...]
    val target_distance_meters: Int? = null,
    val seed: Int? = null
)

data class RouteCoordDto(
    val lon: Double,
    val lat: Double,
    val ele: Double? = null
)

data class RouteInstructionDto(
    val instruction: String,
    val name: String = "",
    val distance_meters: Double = 0.0,
    val duration_seconds: Int = 0,
    val type: Int = 0,
    val waypoint_index: Int = 0,
    val lat: Double? = null,
    val lon: Double? = null
)

data class RouteOptionDto(
    val option_label: String = "Recommended Route",
    val profile: String = "foot-walking",
    val distance_meters: Double = 0.0,
    val duration_seconds: Int = 0,
    val ascent_meters: Double? = null,
    val descent_meters: Double? = null,
    val points: List<RouteCoordDto> = emptyList(),
    val instructions: List<RouteInstructionDto> = emptyList()
)

data class DirectionsProxyResponse(
    val success: Boolean,
    val code: String? = null,
    val message: String? = null,
    val provider: String? = null,
    val profile: String? = null,
    val mode: String? = null,
    val target_distance_meters: Int? = null,
    val routes: List<RouteOptionDto> = emptyList()
)

data class GeocodePlaceDto(
    val name: String,
    val subtitle: String = "",
    val latitude: Double,
    val longitude: Double,
    val type: String = "place"
)

data class GeocodeResponse(
    val success: Boolean,
    val provider: String? = null,
    val places: List<GeocodePlaceDto> = emptyList(),
    val message: String? = null
)

data class SavedRouteSyncRequest(
    val action: String, // save | rename | toggle_favourite | delete | mark_used
    val client_route_id: String,
    val name: String? = null,
    val activity_type: String? = null,
    val is_circular: Boolean? = null,
    val start_name: String? = null,
    val start_lat: Double? = null,
    val start_lon: Double? = null,
    val destination_name: String? = null,
    val destination_lat: Double? = null,
    val destination_lon: Double? = null,
    val waypoints_json: String? = null,
    val geometry_json: String? = null,
    val instructions_json: String? = null,
    val distance_meters: Double? = null,
    val estimated_duration_seconds: Long? = null,
    val elevation_gain_meters: Double? = null,
    val elevation_loss_meters: Double? = null,
    val is_favourite: Boolean? = null
)

data class SavedRouteServerDto(
    val id: Int,
    val client_route_id: String,
    val name: String,
    val activity_type: String,
    val is_circular: Boolean,
    val start_name: String,
    val start_lat: Double,
    val start_lon: Double,
    val destination_name: String,
    val destination_lat: Double,
    val destination_lon: Double,
    val waypoints_json: String? = null,
    val geometry_json: String,
    val instructions_json: String? = null,
    val distance_meters: Double,
    val estimated_duration_seconds: Long,
    val elevation_gain_meters: Double? = null,
    val elevation_loss_meters: Double? = null,
    val is_favourite: Boolean = false,
    val is_private: Boolean = true,
    val last_used_at: String? = null,
    val created_at: String = ""
)

data class SavedRoutesListResponse(
    val success: Boolean,
    val routes: List<SavedRouteServerDto> = emptyList(),
    val message: String? = null
)

interface RouteApi {

    @POST("route_directions.php")
    suspend fun getDirections(
        @Body request: DirectionsProxyRequest
    ): Response<DirectionsProxyResponse>

    @GET("route_geocode.php")
    suspend fun searchPlaces(
        @Query("q") query: String,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("limit") limit: Int = 6
    ): Response<GeocodeResponse>

    @GET("routes_sync.php")
    suspend fun getSavedRoutes(): Response<SavedRoutesListResponse>

    @POST("routes_sync.php")
    suspend fun syncSavedRoute(
        @Body request: SavedRouteSyncRequest
    ): Response<BaseResponse>
}
