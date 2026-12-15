package com.kinetra.app.ui.routes

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.tracking.model.ActivityType
import com.kinetra.app.tracking.model.GpsPoint
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.tracking.route.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class RoutePlannerTab(val title: String) {
    PLAN("Plan Route"),
    EXPLORE("Explore"),
    SAVED("Saved Routes")
}

enum class SavedRoutesFilter(val title: String) {
    ALL("All"),
    FAVOURITES("Favourites"),
    RECENT("Recent")
}

enum class MapPickTarget {
    NONE,
    START,
    DESTINATION,
    WAYPOINT
}

data class RoutePlannerUiState(
    val activeTab: RoutePlannerTab = RoutePlannerTab.PLAN,
    val savedFilter: SavedRoutesFilter = SavedRoutesFilter.ALL,
    val activityType: ActivityType = ActivityType.RUNNING,
    val isCircularMode: Boolean = false,
    val targetDistanceKm: Double = 5.0,

    val startPoint: RouteWaypoint? = null,
    val destinationPoint: RouteWaypoint? = null,
    val intermediateWaypoints: List<RouteWaypoint> = emptyList(),
    val mapPickTarget: MapPickTarget = MapPickTarget.NONE,

    val searchQuery: String = "",
    val searchResults: List<GeocodedPlace> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,

    val candidateRoutes: List<PlannedRoute> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val isCalculating: Boolean = false,
    val calculationError: String? = null,
    val isKeyMissingError: Boolean = false,

    val inspectedRoute: PlannedRoute? = null,
    val currentUserLocation: GpsPoint? = null,
    val statusMessage: String? = null
) {
    val selectedCandidate: PlannedRoute?
        get() = candidateRoutes.getOrNull(selectedCandidateIndex)
}

class RoutePlannerViewModel(
    private val routeProvider: RouteProvider = OpenRouteServiceProvider(),
    private val geocodingProvider: GeocodingProvider = PhotonGeocodingProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutePlannerUiState())
    val uiState: StateFlow<RoutePlannerUiState> = _uiState.asStateFlow()

    val savedRoutes: StateFlow<List<PlannedRoute>> = RouteRepository.savedRoutes
    val exploreRoutes: StateFlow<List<PlannedRoute>> = RouteRepository.exploreRoutes

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, calculationError = null, searchError = null) }
    }

    fun selectTab(tab: RoutePlannerTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == RoutePlannerTab.SAVED) {
            viewModelScope.launch { RouteRepository.refreshFromBackend() }
        }
    }

    fun setSavedFilter(filter: SavedRoutesFilter) {
        _uiState.update { it.copy(savedFilter = filter) }
    }

    fun setActivityType(type: ActivityType) {
        if (type in listOf(ActivityType.RUNNING, ActivityType.WALKING, ActivityType.CYCLING)) {
            _uiState.update { it.copy(activityType = type, candidateRoutes = emptyList()) }
        }
    }

    fun setCircularMode(circular: Boolean) {
        _uiState.update {
            it.copy(
                isCircularMode = circular,
                candidateRoutes = emptyList(),
                calculationError = null
            )
        }
    }

    fun setTargetDistanceKm(km: Double) {
        _uiState.update { it.copy(targetDistanceKm = km.coerceIn(0.5, 150.0)) }
    }

    fun setMapPickTarget(target: MapPickTarget) {
        _uiState.update { it.copy(mapPickTarget = target) }
    }

    fun onMapTapped(lat: Double, lon: Double) {
        val currentTarget = _uiState.value.mapPickTarget
        val coordLabel = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        when (currentTarget) {
            MapPickTarget.START -> {
                _uiState.update {
                    it.copy(
                        startPoint = RouteWaypoint("Map Pin ($coordLabel)", lat, lon, "Selected on map"),
                        mapPickTarget = MapPickTarget.NONE,
                        candidateRoutes = emptyList()
                    )
                }
            }
            MapPickTarget.DESTINATION -> {
                _uiState.update {
                    it.copy(
                        destinationPoint = RouteWaypoint("Destination ($coordLabel)", lat, lon, "Selected on map"),
                        mapPickTarget = MapPickTarget.NONE,
                        candidateRoutes = emptyList()
                    )
                }
            }
            MapPickTarget.WAYPOINT -> {
                _uiState.update {
                    it.copy(
                        intermediateWaypoints = it.intermediateWaypoints + RouteWaypoint("Stop ${it.intermediateWaypoints.size + 1}", lat, lon, coordLabel),
                        mapPickTarget = MapPickTarget.NONE,
                        candidateRoutes = emptyList()
                    )
                }
            }
            MapPickTarget.NONE -> Unit
        }
    }

    fun swapStartAndDestination() {
        _uiState.update {
            it.copy(
                startPoint = it.destinationPoint,
                destinationPoint = it.startPoint,
                intermediateWaypoints = it.intermediateWaypoints.reversed(),
                candidateRoutes = emptyList()
            )
        }
    }

    fun removeIntermediateWaypoint(index: Int) {
        _uiState.update { state ->
            state.copy(
                intermediateWaypoints = state.intermediateWaypoints.filterIndexed { i, _ -> i != index },
                candidateRoutes = emptyList()
            )
        }
    }

    fun selectPlaceForTarget(place: GeocodedPlace, target: MapPickTarget) {
        val wp = RouteWaypoint(place.name, place.latitude, place.longitude, place.subtitle)
        _uiState.update { state ->
            when (target) {
                MapPickTarget.START -> state.copy(startPoint = wp, searchResults = emptyList(), searchQuery = "", candidateRoutes = emptyList())
                MapPickTarget.DESTINATION -> state.copy(destinationPoint = wp, searchResults = emptyList(), searchQuery = "", candidateRoutes = emptyList())
                MapPickTarget.WAYPOINT -> state.copy(
                    intermediateWaypoints = state.intermediateWaypoints + wp,
                    searchResults = emptyList(),
                    searchQuery = "",
                    candidateRoutes = emptyList()
                )
                MapPickTarget.NONE -> state
            }
        }
    }

    fun selectSavedLocationAsDestination(route: PlannedRoute) {
        val dest = route.destinationPoint ?: route.waypoints.lastOrNull()?.let {
            RouteWaypoint(route.name, it.latitude, it.longitude, "From saved route")
        } ?: return
        _uiState.update {
            it.copy(destinationPoint = dest, candidateRoutes = emptyList())
        }
    }

    @SuppressLint("MissingPermission")
    fun useCurrentLocation(context: Context, target: MapPickTarget = MapPickTarget.START) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val gpsLoc = runCatching { lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
            val netLoc = runCatching { lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            val best = gpsLoc ?: netLoc

            if (best == null) {
                _uiState.update {
                    it.copy(
                        calculationError = "Current GPS fix unavailable right now. Ensure Emulator Extended Controls / Location has a coordinate set, or search/tap on the map."
                    )
                }
                return
            }

            val pt = GpsPoint(best.latitude, best.longitude)
            val wp = RouteWaypoint("My Current Location", best.latitude, best.longitude, "GPS fix")
            _uiState.update { state ->
                when (target) {
                    MapPickTarget.DESTINATION -> state.copy(destinationPoint = wp, currentUserLocation = pt, calculationError = null, candidateRoutes = emptyList())
                    else -> state.copy(startPoint = wp, currentUserLocation = pt, calculationError = null, candidateRoutes = emptyList())
                }
            }
        } catch (_: SecurityException) {
            _uiState.update {
                it.copy(calculationError = "Location permission denied. You can still search places or tap points on the map.")
            }
        }
    }

    fun searchPlaces(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            val bias = _uiState.value.currentUserLocation ?: _uiState.value.startPoint?.let { GpsPoint(it.latitude, it.longitude) }
            geocodingProvider.searchPlaces(query, bias?.latitude, bias?.longitude).fold(
                onSuccess = { places ->
                    _uiState.update {
                        it.copy(
                            searchResults = places,
                            isSearching = false,
                            searchError = if (places.isEmpty()) "No matching places found." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSearching = false, searchError = err.message) }
                }
            )
        }
    }

    fun calculateRoutes() {
        val state = _uiState.value
        val start = state.startPoint
        if (start == null) {
            _uiState.update { it.copy(calculationError = "Select a starting point (Current Location, Search, or Map Tap).") }
            return
        }
        if (!state.isCircularMode && state.destinationPoint == null) {
            _uiState.update { it.copy(calculationError = "Select a destination or switch to Circular Loop mode.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCalculating = true,
                    calculationError = null,
                    isKeyMissingError = false,
                    candidateRoutes = emptyList()
                )
            }

            val result = if (state.isCircularMode) {
                val targetMeters = (state.targetDistanceKm * 1000.0).toInt()
                routeProvider.calculateCircularRoute(state.activityType, start, targetMeters)
            } else {
                routeProvider.calculatePointToPointRoutes(
                    activityType = state.activityType,
                    start = start,
                    destination = state.destinationPoint!!,
                    intermediates = state.intermediateWaypoints
                )
            }

            result.fold(
                onSuccess = { routes ->
                    _uiState.update {
                        it.copy(
                            isCalculating = false,
                            candidateRoutes = routes,
                            selectedCandidateIndex = 0,
                            inspectedRoute = routes.firstOrNull()
                        )
                    }
                },
                onFailure = { err ->
                    val isMissingKey = err is RoutingConfigurationException && err.code == "ORS_KEY_MISSING"
                    _uiState.update {
                        it.copy(
                            isCalculating = false,
                            calculationError = err.message ?: "Unable to calculate route.",
                            isKeyMissingError = isMissingKey
                        )
                    }
                }
            )
        }
    }

    fun selectCandidateRoute(index: Int) {
        val route = _uiState.value.candidateRoutes.getOrNull(index) ?: return
        _uiState.update { it.copy(selectedCandidateIndex = index, inspectedRoute = route) }
    }

    fun inspectRoute(route: PlannedRoute) {
        _uiState.update { it.copy(inspectedRoute = route) }
    }

    fun saveRoute(route: PlannedRoute, customName: String? = null) {
        viewModelScope.launch {
            val saved = RouteRepository.saveRoute(route, customName)
            _uiState.update { state ->
                state.copy(
                    inspectedRoute = if (state.inspectedRoute?.id == route.id) saved else state.inspectedRoute,
                    candidateRoutes = state.candidateRoutes.map { if (it.id == route.id) saved else it },
                    statusMessage = "Saved \"${saved.name}\" privately."
                )
            }
        }
    }

    fun renameRoute(routeId: String, newName: String) {
        viewModelScope.launch {
            RouteRepository.renameRoute(routeId, newName)
            _uiState.update { state ->
                state.copy(
                    inspectedRoute = if (state.inspectedRoute?.id == routeId) state.inspectedRoute.copy(name = newName) else state.inspectedRoute,
                    statusMessage = "Route renamed."
                )
            }
        }
    }

    fun toggleFavourite(routeId: String) {
        viewModelScope.launch {
            RouteRepository.toggleFavourite(routeId)
            _uiState.update { state ->
                val cur = state.inspectedRoute
                state.copy(
                    inspectedRoute = if (cur?.id == routeId) cur.copy(isFavourite = !cur.isFavourite) else cur
                )
            }
        }
    }

    fun deleteRoute(routeId: String) {
        viewModelScope.launch {
            RouteRepository.deleteRoute(routeId)
            _uiState.update {
                it.copy(inspectedRoute = null, statusMessage = "Route deleted.")
            }
        }
    }

    fun prepareRouteForWorkout(route: PlannedRoute) {
        RouteRepository.selectRoute(route)
        viewModelScope.launch { RouteRepository.markRouteUsed(route.id) }
    }

    fun estimateDuration(route: PlannedRoute): PersonalizedDurationEstimate {
        return RouteRepository.estimateDurationForUser(route, WorkoutRepository.workouts.value)
    }

    /**
     * One-tap route recalculation from user's current position to destination.
     */
    suspend fun recalculateFromCurrentPosition(
        currentPos: GpsPoint,
        activeRoute: PlannedRoute
    ): Result<PlannedRoute> {
        val destination = activeRoute.destinationPoint
            ?: activeRoute.waypoints.lastOrNull()?.let { RouteWaypoint("Destination", it.latitude, it.longitude) }
            ?: return Result.failure(IllegalStateException("Route has no destination."))

        val start = RouteWaypoint("Current Location", currentPos.latitude, currentPos.longitude)
        val res = routeProvider.calculatePointToPointRoutes(activeRoute.activityType, start, destination)
        return res.map { list ->
            val newRoute = list.first().copy(id = activeRoute.id, name = activeRoute.name)
            RouteRepository.selectRoute(newRoute)
            newRoute
        }
    }
}
