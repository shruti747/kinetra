package com.kinetra.app.tracking.hydration

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.kinetra.app.tracking.model.ActivityType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local per-sport preference manager for KINETRA Hydration Reminders.
 * Stores independent preferences for Walking, Running, and Cycling in SharedPreferences.
 */
object HydrationPreferencesManager {

    private const val PREFS_NAME = "kinetra_hydration_prefs"
    private const val KEY_PREFIX_SPORT = "hydration_pref_"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null

    private val supportedSports = listOf(
        ActivityType.WALKING,
        ActivityType.RUNNING,
        ActivityType.CYCLING
    )

    private val _preferences = MutableStateFlow(defaultMap())
    val preferences: StateFlow<Map<ActivityType, HydrationSportPreference>> = _preferences.asStateFlow()

    private fun defaultMap(): Map<ActivityType, HydrationSportPreference> =
        supportedSports.associateWith { HydrationSportPreference.defaultFor(it) }

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = mutableMapOf<ActivityType, HydrationSportPreference>()
        for (sport in supportedSports) {
            val raw = prefs?.getString("$KEY_PREFIX_SPORT${sport.name}", null)
            val parsed = if (!raw.isNullOrBlank()) {
                runCatching { gson.fromJson(raw, HydrationSportPreference::class.java) }.getOrNull()
            } else {
                null
            }
            loaded[sport] = sanitize(parsed ?: HydrationSportPreference.defaultFor(sport))
        }
        _preferences.value = loaded
    }

    fun getPreference(activityType: ActivityType): HydrationSportPreference {
        return _preferences.value[activityType] ?: HydrationSportPreference.defaultFor(activityType)
    }

    fun updatePreference(activityType: ActivityType, preference: HydrationSportPreference) {
        val clean = sanitize(preference)
        val updated = _preferences.value.toMutableMap()
        updated[activityType] = clean
        _preferences.value = updated
        prefs?.edit()?.putString("$KEY_PREFIX_SPORT${activityType.name}", gson.toJson(clean))?.apply()
    }

    fun setEnabled(activityType: ActivityType, enabled: Boolean) {
        updatePreference(activityType, getPreference(activityType).copy(enabled = enabled))
    }

    fun setMode(activityType: ActivityType, mode: HydrationReminderMode) {
        updatePreference(activityType, getPreference(activityType).copy(mode = mode))
    }

    fun setTimeIntervalMinutes(activityType: ActivityType, minutes: Int) {
        val valid = HydrationIntervalPresets.validateTimeMinutes(minutes) ?: return
        updatePreference(activityType, getPreference(activityType).copy(timeIntervalMinutes = valid))
    }

    fun setDistanceIntervalKm(activityType: ActivityType, km: Double) {
        val valid = HydrationIntervalPresets.validateDistanceKm(km) ?: return
        updatePreference(activityType, getPreference(activityType).copy(distanceIntervalKm = valid))
    }

    private fun sanitize(pref: HydrationSportPreference): HydrationSportPreference {
        return pref.copy(
            timeIntervalMinutes = pref.timeIntervalMinutes.coerceIn(
                HydrationIntervalPresets.MIN_CUSTOM_TIME_MINUTES,
                HydrationIntervalPresets.MAX_CUSTOM_TIME_MINUTES
            ),
            distanceIntervalKm = pref.distanceIntervalKm.coerceIn(
                HydrationIntervalPresets.MIN_CUSTOM_DISTANCE_KM,
                HydrationIntervalPresets.MAX_CUSTOM_DISTANCE_KM
            )
        )
    }

    fun resetForTesting() {
        prefs = null
        _preferences.value = defaultMap()
    }
}
