package com.kinetra.app.tracking.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Genuine hardware step counter reader using Android's `Sensor.TYPE_STEP_COUNTER`.
 *
 * - Never invents estimated steps when hardware sensor or permission is unavailable.
 * - Tracks only active session steps (excludes paused intervals).
 */
class PhoneStepTracker(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private var isListening = false
    private var isPaused = false
    private var lastRawCumulativeSteps: Int? = null
    private var accumulatedSessionSteps = 0

    fun isHardwareAvailable(): Boolean = stepSensor != null

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isAvailableAndPermitted(): Boolean = isHardwareAvailable() && hasActivityRecognitionPermission()

    fun getCurrentSessionStepsOrNull(): Int? {
        return if (isAvailableAndPermitted() && isListening) accumulatedSessionSteps else null
    }

    fun getStatusLabel(): String {
        return when {
            !isHardwareAvailable() -> "Step sensor unavailable on phone"
            !hasActivityRecognitionPermission() -> "Activity permission required"
            else -> "Phone Step Sensor"
        }
    }

    fun startSession() {
        accumulatedSessionSteps = 0
        lastRawCumulativeSteps = null
        isPaused = false

        if (!isAvailableAndPermitted()) {
            isListening = false
            return
        }

        val sensor = stepSensor ?: return
        try {
            sensorManager?.unregisterListener(this)
            isListening = sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
        } catch (_: Exception) {
            isListening = false
        }
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        if (!paused) {
            // Reset anchor so steps taken while paused aren't added
            lastRawCumulativeSteps = null
        }
    }

    fun stopSession() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) { }
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val totalSinceBoot = event.values.firstOrNull()?.toInt() ?: return

        if (isPaused) {
            lastRawCumulativeSteps = totalSinceBoot
            return
        }

        val previous = lastRawCumulativeSteps
        if (previous != null && totalSinceBoot >= previous) {
            accumulatedSessionSteps += (totalSinceBoot - previous)
        }
        lastRawCumulativeSteps = totalSinceBoot
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
