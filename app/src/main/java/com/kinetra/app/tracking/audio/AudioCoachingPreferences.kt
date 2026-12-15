package com.kinetra.app.tracking.audio

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Type of announcement trigger: either distance-based (kilometres) or time-based (minutes).
 */
enum class AnnouncementType(val displayName: String) {
    DISTANCE("Distance-Based"),
    TIME("Time-Based")
}

/**
 * Customizable announcement interval options for Audio Coaching.
 */
enum class AnnouncementFrequency(
    val type: AnnouncementType,
    val intervalMeters: Double,
    val intervalSeconds: Long,
    val displayName: String,
    val shortLabel: String
) {
    EVERY_1_KM(AnnouncementType.DISTANCE, 1000.0, 0L, "Every 1 km", "1 km"),
    EVERY_2_KM(AnnouncementType.DISTANCE, 2000.0, 0L, "Every 2 km", "2 km"),
    EVERY_5_KM(AnnouncementType.DISTANCE, 5000.0, 0L, "Every 5 km", "5 km"),
    EVERY_5_MIN(AnnouncementType.TIME, 0.0, 300L, "Every 5 minutes", "5 min"),
    EVERY_10_MIN(AnnouncementType.TIME, 0.0, 600L, "Every 10 minutes", "10 min"),
    EVERY_15_MIN(AnnouncementType.TIME, 0.0, 900L, "Every 15 minutes", "15 min");

    companion object {
        val distanceOptions = listOf(EVERY_1_KM, EVERY_2_KM, EVERY_5_KM)
        val timeOptions = listOf(EVERY_5_MIN, EVERY_10_MIN, EVERY_15_MIN)
    }
}

/**
 * Persistent user settings for Audio-Assisted Coaching.
 *
 * @param enabled Whether audio coaching is enabled globally. Default is false for new users.
 * @param frequency The configured interval trigger for periodic updates during a workout.
 */
data class AudioCoachingSettings(
    val enabled: Boolean = false,
    val frequency: AnnouncementFrequency = AnnouncementFrequency.EVERY_1_KM
)

/**
 * Persistent manager for KINETRA Audio-Assisted Fitness Coaching preferences.
 * Stores settings in local SharedPreferences and survives application restarts.
 */
object AudioCoachingManager {
    private const val PREFS_NAME = "kinetra_audio_coaching_prefs"
    private const val KEY_ENABLED = "audio_coaching_enabled"
    private const val KEY_FREQUENCY = "audio_coaching_frequency"

    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(AudioCoachingSettings())
    val settings: StateFlow<AudioCoachingSettings> = _settings.asStateFlow()

    fun initialize(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        // Default: false for new users
        val enabled = sp.getBoolean(KEY_ENABLED, false)

        val freqName = sp.getString(KEY_FREQUENCY, null)
        val frequency = freqName?.let {
            runCatching { AnnouncementFrequency.valueOf(it) }.getOrNull()
        } ?: AnnouncementFrequency.EVERY_1_KM

        _settings.value = AudioCoachingSettings(
            enabled = enabled,
            frequency = frequency
        )
    }

    fun setEnabled(enabled: Boolean) {
        val updated = _settings.value.copy(enabled = enabled)
        _settings.value = updated
        prefs?.edit()?.putBoolean(KEY_ENABLED, enabled)?.apply()
    }

    fun setFrequency(frequency: AnnouncementFrequency) {
        val updated = _settings.value.copy(frequency = frequency)
        _settings.value = updated
        prefs?.edit()?.putString(KEY_FREQUENCY, frequency.name)?.apply()
    }

    /**
     * For testing: resets to default values.
     */
    fun resetForTesting(initialSettings: AudioCoachingSettings = AudioCoachingSettings()) {
        _settings.value = initialSettings
        prefs?.edit()?.clear()?.apply()
    }
}
