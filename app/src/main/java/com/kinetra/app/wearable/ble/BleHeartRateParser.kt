package com.kinetra.app.wearable.ble

import com.kinetra.app.wearable.HeartRateReading

/**
 * Standard Bluetooth SIG parser for Heart Rate Profile (GATT 0x180D, Characteristic 0x2A37)
 * and Battery Service (GATT 0x180F, Characteristic 0x2A19).
 */
object BleHeartRateParser {

    /**
     * Parses raw Bluetooth GATT bytes from Characteristic 0x2A37.
     *
     * @param bytes Raw byte array received from BluetoothGattCallback.onCharacteristicChanged
     * @return Formatted [HeartRateReading] or null if packet is corrupted/incomplete.
     */
    fun parseHeartRateMeasurement(bytes: ByteArray?): HeartRateReading? {
        if (bytes == null || bytes.isEmpty()) return null

        val flags = bytes[0].toInt() and 0xFF
        val isFormatUint16 = (flags and 0x01) != 0
        val isSensorContactSupported = (flags and 0x02) != 0
        val isSensorContactDetected = if (isSensorContactSupported) {
            (flags and 0x04) != 0
        } else {
            null
        }
        val isEnergyExpendedPresent = (flags and 0x08) != 0
        val isRrIntervalPresent = (flags and 0x10) != 0

        var offset = 1

        // Parse BPM value
        val bpm = if (isFormatUint16) {
            if (bytes.size < offset + 2) return null
            val low = bytes[offset].toInt() and 0xFF
            val high = bytes[offset + 1].toInt() and 0xFF
            offset += 2
            (high shl 8) or low
        } else {
            if (bytes.size < offset + 1) return null
            val value = bytes[offset].toInt() and 0xFF
            offset += 1
            value
        }

        // Parse Energy Expended if present (in kJ)
        var energyExpended: Int? = null
        if (isEnergyExpendedPresent) {
            if (bytes.size >= offset + 2) {
                val low = bytes[offset].toInt() and 0xFF
                val high = bytes[offset + 1].toInt() and 0xFF
                energyExpended = (high shl 8) or low
                offset += 2
            }
        }

        // Parse RR-Intervals if present (resolution 1/1024s, converted to milliseconds)
        val rrIntervals = mutableListOf<Int>()
        if (isRrIntervalPresent) {
            while (offset + 1 < bytes.size) {
                val low = bytes[offset].toInt() and 0xFF
                val high = bytes[offset + 1].toInt() and 0xFF
                val rawRr = (high shl 8) or low
                // 1/1024 second = ~0.9765 ms
                val rrMs = (rawRr * 1000) / 1024
                rrIntervals.add(rrMs)
                offset += 2
            }
        }

        return HeartRateReading(
            bpm = bpm,
            accuracy = if (isSensorContactDetected == false) 1 else 3,
            sensorContactDetected = isSensorContactDetected,
            energyExpendedJoules = energyExpended?.times(1000), // convert kJ to Joules
            rrIntervalsMs = rrIntervals,
            timestamp = System.currentTimeMillis()
        )
    }

    /**
     * Parses raw Bluetooth GATT bytes from Characteristic 0x2A19 (Battery Level).
     *
     * @param bytes Raw byte array received from BluetoothGattCallback
     * @return Battery percentage (0..100) or null if invalid.
     */
    fun parseBatteryLevel(bytes: ByteArray?): Int? {
        if (bytes == null || bytes.isEmpty()) return null
        val level = bytes[0].toInt() and 0xFF
        return level.coerceIn(0, 100)
    }

    /**
     * Maps Body Sensor Location byte from Characteristic 0x2A38 to human-readable text.
     */
    fun parseBodySensorLocation(bytes: ByteArray?): String {
        if (bytes == null || bytes.isEmpty()) return "Other"
        return when (bytes[0].toInt() and 0xFF) {
            0 -> "Other"
            1 -> "Chest"
            2 -> "Wrist"
            3 -> "Finger"
            4 -> "Hand"
            5 -> "Ear Lobe"
            6 -> "Foot"
            else -> "Unknown"
        }
    }
}
