package com.kinetra.app.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.community.model.EventDto
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class EventItem(
    val title: String,
    val category: String,
    val date: String,
    val distance: String,
    val fee: String,
    val location: String,
    val isFeatured: Boolean = false,
    val id: Int = 0,
    val status: String = "published",
    val rawEvent: EventDto? = null
)

data class DiscoverUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "All sports",
    val isLoading: Boolean = false,
    val events: List<EventItem> = emptyList()
)

class DiscoverViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(DiscoverUiState())
    val uiState: StateFlow<DiscoverUiState> = _uiState.asStateFlow()

    init {
        refreshEvents()
    }

    fun refreshEvents() {
        if (!SessionManager.isAuthenticated()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val resp = RetrofitClient.communityApi.getEvents()
                val dtoList = resp.body()?.events.orEmpty()
                val mapped = dtoList.mapIndexed { idx, ev ->
                    EventItem(
                        id = ev.id,
                        title = ev.title,
                        category = ev.sport.uppercase(Locale.US),
                        date = buildString {
                            append(ev.event_date)
                            ev.event_time?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                        },
                        distance = ev.distance_km?.let { String.format(Locale.US, "%.1f km", it) } ?: "Open",
                        fee = if (ev.entry_fee <= 0.0) "Free" else String.format(Locale.US, "£%.0f", ev.entry_fee),
                        location = ev.venue,
                        isFeatured = idx == 0,
                        status = ev.status,
                        rawEvent = ev
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    events = mapped
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectCategory(category: String) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }
}
