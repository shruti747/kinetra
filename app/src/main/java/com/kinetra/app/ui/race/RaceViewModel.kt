package com.kinetra.app.ui.race

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.community.model.EventDto
import com.kinetra.app.community.model.EventRegisterRequest
import com.kinetra.app.data.RetrofitClient
import com.kinetra.app.data.SessionManager
import com.kinetra.app.data.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

data class RaceUiState(
    val eventId: Int = 0,
    val raceTitle: String = "KINETRA Event",
    val sport: String = "RUNNING",
    val status: String = "published",
    val raceDate: String = "--",
    val raceTime: String? = null,
    val location: String = "--",
    val locality: String? = null,
    val distance: String = "--",
    val fee: String = "Free",
    val elevation: String = "Standard Course",
    val description: String = "Loading event details...",
    val participantName: String = "KINETRA Athlete",
    val emergencyContact: String = "Profile contact",
    val registrationReference: String = "KTR-PENDING",
    val isRegistered: Boolean = false,
    val isLoadingEvent: Boolean = false,
    val isSubmittingRegistration: Boolean = false,
    val errorMessage: String? = null
)

class RaceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(RaceUiState())
    val uiState: StateFlow<RaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            UserSession.userProfile.collect { profile ->
                val name = profile.name.ifBlank { "KINETRA Athlete" }
                val phone = profile.phone?.takeIf { it.isNotBlank() } ?: profile.email
                _uiState.update {
                    it.copy(
                        participantName = name,
                        emergencyContact = phone
                    )
                }
            }
        }
    }

    fun selectEvent(event: EventDto) {
        val feeText = if (event.entry_fee <= 0.0) "Free" else String.format(Locale.US, "£%.2f", event.entry_fee)
        val distText = event.distance_km?.let { String.format(Locale.US, "%.1f km", it) } ?: "Open Distance"
        val dateLabel = buildString {
            append(event.event_date)
            event.event_time?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
        }
        _uiState.update {
            it.copy(
                eventId = event.id,
                raceTitle = event.title,
                sport = event.sport.uppercase(Locale.US),
                status = event.status,
                raceDate = dateLabel,
                raceTime = event.event_time,
                location = event.venue,
                locality = event.locality,
                distance = distText,
                fee = feeText,
                description = event.description?.takeIf { d -> d.isNotBlank() }
                    ?: "${event.sport} event at ${event.venue}.",
                isRegistered = event.is_registered,
                isLoadingEvent = false,
                errorMessage = null
            )
        }
    }

    fun loadEventById(eventId: Int) {
        if (eventId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvent = true, errorMessage = null) }
            try {
                val resp = RetrofitClient.communityApi.getEvents()
                val found = resp.body()?.events?.firstOrNull { it.id == eventId }
                if (found != null) {
                    selectEvent(found)
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingEvent = false,
                            errorMessage = "Event #$eventId is no longer available or is unpublished."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingEvent = false,
                        errorMessage = e.localizedMessage ?: "Unable to load event details."
                    )
                }
            }
        }
    }

    fun submitRegistration(onSuccess: () -> Unit) {
        val current = _uiState.value
        if (current.eventId <= 0) {
            _uiState.update { it.copy(errorMessage = "Please select an event from the Events list first.") }
            return
        }
        if (current.status != "published") {
            _uiState.update {
                it.copy(errorMessage = "Registration is not open for this event (${current.status}).")
            }
            return
        }
        if (!SessionManager.isAuthenticated()) {
            _uiState.update { it.copy(errorMessage = "Please sign in to register for events.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRegistration = true, errorMessage = null) }
            try {
                val resp = RetrofitClient.communityApi.registerForEvent(
                    EventRegisterRequest(event_id = current.eventId)
                )
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.success) {
                    _uiState.update {
                        it.copy(
                            isSubmittingRegistration = false,
                            isRegistered = true,
                            registrationReference = body.registration_reference ?: "KTR-${current.eventId}",
                            errorMessage = null
                        )
                    }
                    onSuccess()
                } else {
                    val errText = try {
                        val raw = resp.errorBody()?.string()
                        if (!raw.isNullOrBlank()) JSONObject(raw).optString("message", "Registration failed.") else "Registration failed."
                    } catch (_: Exception) {
                        body?.message ?: "Registration failed (${resp.code()})."
                    }
                    _uiState.update {
                        it.copy(isSubmittingRegistration = false, errorMessage = errText)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingRegistration = false,
                        errorMessage = e.localizedMessage ?: "Network error while registering."
                    )
                }
            }
        }
    }
}
