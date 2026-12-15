package com.kinetra.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.data.UserSession
import com.kinetra.app.tracking.engine.TrackingEngine
import com.kinetra.app.tracking.repository.WorkoutRepository
import com.kinetra.app.wearable.healthconnect.HealthConnectRepository
import com.kinetra.app.wearable.healthconnect.HealthConnectStatus
import com.kinetra.app.wearable.healthconnect.HealthConnectSyncState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val athleteName: String = "Athlete",
    val dateString: String = "",
    val locationString: String = "KINETRA",
    val nextRaceName: String = "NO UPCOMING RACE",
    val nextRaceDate: String = "Check Events for schedule",
    val nextRaceLocation: String = "Events Hub",
    val nextRaceFee: String = "--",
    val weeklyMileage: String = "0.0 km",
    val personalBest: String = "--:--",
    val pbAvgPace: String = "--:-- /km",
    val lastActivityTitle: String = "No recent workout yet",
    val lastActivityTime: String = "--:--",
    val lastActivityDate: String = "NONE",
    val aiRecommendation: String = "Start a live workout to unlock personalized pace and recovery guidance."
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState(dateString = todayFormatted()))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val hcStatus: StateFlow<HealthConnectStatus?> = HealthConnectRepository.status
    val hcSyncState: StateFlow<HealthConnectSyncState> = HealthConnectRepository.syncState
    val dailyStepGoal: StateFlow<Int> = DailyStepGoalManager.dailyStepGoal

    fun syncStepsIfNeeded(context: Context) {
        viewModelScope.launch {
            HealthConnectRepository.syncIfNeeded(context)
        }
    }

    fun refreshStepsNow(context: Context) {
        viewModelScope.launch {
            HealthConnectRepository.syncNow(context)
        }
    }

    fun handleHealthConnectPermissionResult(context: Context, granted: Set<String>) {
        viewModelScope.launch {
            HealthConnectRepository.handlePermissionResult(context, granted)
        }
    }

    fun updateDailyStepGoal(steps: Int) {
        DailyStepGoalManager.updateGoal(steps)
    }

    init {
        viewModelScope.launch {
            UserSession.userProfile.collect { profile ->
                val firstName = if (profile.id > 0) {
                    resolveAthleteGreetingName(profile.name)
                } else {
                    "Athlete"
                }
                val location = profile.location
                    ?.trim()
                    ?.uppercase(Locale.getDefault())
                    .orEmpty()
                    .ifBlank { "KINETRA ATHLETE" }

                _uiState.update {
                    it.copy(
                        athleteName = firstName,
                        dateString = todayFormatted(),
                        locationString = location
                    )
                }
            }
        }

        viewModelScope.launch {
            WorkoutRepository.workouts.collect { workouts ->
                val now = System.currentTimeMillis()
                val weekAgo = now - 7L * 24L * 60L * 60L * 1000L
                val weeklyKm = workouts
                    .filter { it.endTimeMillis >= weekAgo || it.startTimeMillis >= weekAgo }
                    .sumOf { it.distanceMeters } / 1000.0

                val latest = workouts.maxByOrNull { it.endTimeMillis }
                val longest = workouts.filter { it.distanceMeters > 0.0 }.maxByOrNull { it.distanceMeters }
                val fastestPaceWorkout = workouts
                    .filter { it.distanceMeters >= 500.0 && it.durationSeconds >= 60L }
                    .minByOrNull {
                        TrackingEngine.calculatePaceSecondsPerKm(it.distanceMeters, it.durationSeconds)
                    }

                val lastTitle = latest?.let {
                    String.format(Locale.US, "%s · %.2f km", it.activityType.displayName, it.distanceMeters / 1000.0)
                } ?: "No recent workout yet"

                val lastTime = latest?.let { formatDurationHms(it.durationSeconds) } ?: "--:--"
                val lastDate = latest?.let {
                    SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(it.startTimeMillis)).uppercase(Locale.getDefault())
                } ?: "NONE"

                val pbText = longest?.let {
                    String.format(Locale.US, "%.2f km", it.distanceMeters / 1000.0)
                } ?: "--:--"
                val pbPaceText = fastestPaceWorkout?.let { "${it.averagePaceFormatted} /km" } ?: "--:-- /km"

                val recommendation = when {
                    workouts.isEmpty() -> "Start a Walking, Running, or Cycling session to record real GPS telemetry."
                    weeklyKm < 5.0 -> String.format(Locale.US, "%.1f km logged this week. Add an easy session to build consistency.", weeklyKm)
                    else -> String.format(Locale.US, "%.1f km logged in the last 7 days across %d session(s).", weeklyKm, workouts.size)
                }

                _uiState.update {
                    it.copy(
                        weeklyMileage = String.format(Locale.US, "%.1f km", weeklyKm),
                        personalBest = pbText,
                        pbAvgPace = pbPaceText,
                        lastActivityTitle = lastTitle,
                        lastActivityTime = lastTime,
                        lastActivityDate = lastDate,
                        aiRecommendation = recommendation
                    )
                }
            }
        }
    }

    private fun formatDurationHms(sec: Long): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun clearUserData() {
        _uiState.value = HomeUiState(dateString = todayFormatted())
    }

    private fun todayFormatted(): String {
        return SimpleDateFormat("EEE dd MMM yyyy", Locale.getDefault())
            .format(Date())
            .uppercase(Locale.getDefault())
    }

    companion object {
        internal fun resolveAthleteGreetingName(rawName: String?): String {
            val trimmed = rawName?.trim().orEmpty()
            if (trimmed.isBlank() || trimmed.contains("@")) return "Athlete"
            return trimmed.substringBefore(" ").ifBlank { "Athlete" }
        }
    }
}
