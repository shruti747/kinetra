package com.kinetra.app.wearable.ble

import com.kinetra.app.wearable.DeviceCapabilities
import com.kinetra.app.wearable.WearableBrand
import com.kinetra.app.wearable.WearableDeviceType

/**
 * Intelligent classifier for Bluetooth Low Energy peripherals based on
 * advertised GATT service UUIDs and device naming patterns.
 */
object BleDeviceClassifier {

    /**
     * Infers device brand from name and advertised UUIDs.
     */
    fun classifyBrand(name: String?): WearableBrand {
        val lower = name?.lowercase() ?: return WearableBrand.GENERIC_BLE
        return when {
            lower.contains("huawei") || lower.contains("honor") || lower.contains("gt 4") || lower.contains("gt4") ->
                WearableBrand.HUAWEI
            lower.contains("galaxy") || lower.contains("samsung") || lower.contains("gear") ->
                WearableBrand.SAMSUNG
            lower.contains("garmin") || lower.contains("forerunner") || lower.contains("fenix") ->
                WearableBrand.GARMIN
            lower.contains("amazfit") || lower.contains("zepp") || lower.contains("gtr") || lower.contains("gts") ->
                WearableBrand.AMAZFIT
            else ->
                WearableBrand.GENERIC_BLE
        }
    }

    /**
     * Infers device category from advertised GATT services and name.
     */
    fun classifyType(name: String?, serviceUuids: List<String>): WearableDeviceType {
        val lower = name?.lowercase() ?: ""

        // Check advertised service UUIDs first
        val hasHrService = serviceUuids.any { it.contains("180d", ignoreCase = true) }
        val hasCscService = serviceUuids.any { it.contains("1816", ignoreCase = true) }

        if (hasCscService || lower.contains("cadence") || lower.contains("speed") || lower.contains("cycling")) {
            return WearableDeviceType.CYCLING_SENSOR
        }

        if (lower.contains("hrm") || lower.contains("chest") || lower.contains("strap") ||
            lower.contains("tickr") || lower.contains("polar h") || lower.contains("coospo") ||
            (hasHrService && !lower.contains("watch") && !lower.contains("band"))
        ) {
            return WearableDeviceType.HEART_RATE_MONITOR
        }

        if (lower.contains("band") || lower.contains("fit") || lower.contains("strap") || lower.contains("loop")) {
            return WearableDeviceType.FITNESS_BAND
        }

        if (lower.contains("watch") || lower.contains("gt") || lower.contains("gear") || lower.contains("garmin")) {
            return WearableDeviceType.SMARTWATCH
        }

        return if (hasHrService) WearableDeviceType.HEART_RATE_MONITOR else WearableDeviceType.GENERIC_BLE
    }

    /**
     * Derives estimated device capabilities from advertised services.
     */
    fun deriveCapabilities(serviceUuids: List<String>): DeviceCapabilities {
        val hasHr = serviceUuids.any { it.contains("180d", ignoreCase = true) }
        val hasBattery = serviceUuids.any { it.contains("180f", ignoreCase = true) }
        val hasCycling = serviceUuids.any { it.contains("1816", ignoreCase = true) }
        val hasRunning = serviceUuids.any { it.contains("1814", ignoreCase = true) }

        return DeviceCapabilities(
            hasHeartRate = hasHr,
            hasBatteryLevel = hasBattery,
            hasCyclingCadence = hasCycling,
            hasStepCadence = hasRunning
        )
    }
}
