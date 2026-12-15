package com.kinetra.app.wearable

/**
 * Supported wearable smartwatch and sensor brands in the Kinetra multi-brand architecture.
 */
enum class WearableBrand(val displayName: String, val ecosystem: String) {
    HUAWEI("Huawei Watch GT 4", "Huawei Wear Engine / HarmonyOS"),
    SAMSUNG("Samsung Galaxy Watch", "Samsung Health Services / Wear OS"),
    GARMIN("Garmin Smartwatch", "Garmin Connect IQ Companion SDK"),
    AMAZFIT("Amazfit Smartwatch", "Zepp OS Open Platform"),
    GENERIC_BLE("Bluetooth Fitness Sensor", "Standard Bluetooth GATT Profile"),
    PHONE_FALLBACK("Phone Internal Sensors", "Android Hardware SensorManager")
}

/**
 * Device categories for connected and discovered wearables.
 */
enum class WearableDeviceType(val displayName: String) {
    SMARTWATCH("Smartwatch"),
    FITNESS_BAND("Fitness Band"),
    HEART_RATE_MONITOR("Heart Rate Monitor"),
    CYCLING_SENSOR("Cycling Sensor"),
    GENERIC_BLE("Bluetooth Device"),
    PHONE_SENSORS("Phone Sensors")
}

/**
 * Granular hardware and connection lifecycle states.
 */
enum class WearableConnectionState(val displayName: String) {
    NOT_CONNECTED("Not connected"),
    SEARCHING("Searching for device"),
    DISCOVERED("Device discovered"),
    PAIRING("Pairing in progress"),
    PAIRED("Paired"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    DISCONNECTED("Disconnected"),
    RECONNECTING("Reconnecting"),
    CONNECTION_FAILED("Connection failed"),
    UNSUPPORTED("Unsupported device");

    val isActivelyConnected: Boolean
        get() = this == CONNECTED

    val isInProgress: Boolean
        get() = this == SEARCHING || this == DISCOVERED || this == PAIRING ||
                this == CONNECTING || this == RECONNECTING

    fun toConnectionStatus(): ConnectionStatus = when (this) {
        CONNECTED -> ConnectionStatus.CONNECTED
        CONNECTING, PAIRING, RECONNECTING, SEARCHING -> ConnectionStatus.CONNECTING
        CONNECTION_FAILED, UNSUPPORTED -> ConnectionStatus.ERROR
        else -> ConnectionStatus.DISCONNECTED
    }
}

/**
 * Legacy hardware connection states for backwards compatibility.
 */
enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR;

    fun toWearableConnectionState(): WearableConnectionState = when (this) {
        CONNECTED -> WearableConnectionState.CONNECTED
        CONNECTING -> WearableConnectionState.CONNECTING
        ERROR -> WearableConnectionState.CONNECTION_FAILED
        DISCONNECTED -> WearableConnectionState.NOT_CONNECTED
    }
}

/**
 * Integration data conduit through which health telemetry is received.
 */
enum class WearableDataSource(val displayName: String) {
    BLE_GATT("Direct Bluetooth Low Energy"),
    HEALTH_CONNECT("Android Health Connect"),
    COMPANION_APP("Vendor Companion App"),
    PHONE_HARDWARE("Smartphone Hardware Sensors")
}

/**
 * Explicit capabilities supported by a specific wearable or provider.
 */
data class DeviceCapabilities(
    val hasHeartRate: Boolean = false,
    val hasAccelerometer: Boolean = false,
    val hasGyroscope: Boolean = false,
    val hasGps: Boolean = false,
    val hasBatteryLevel: Boolean = false,
    val hasStepCadence: Boolean = false,
    val hasSpO2: Boolean = false,
    val hasCyclingCadence: Boolean = false,
    val hasCyclingPower: Boolean = false
)

/**
 * Common representation of a smartwatch, fitness band, or BLE sensor device.
 */
data class WearableDevice(
    val id: String,
    val name: String,
    val brand: WearableBrand,
    val model: String = "",
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val capabilities: DeviceCapabilities = DeviceCapabilities(),
    val batteryLevel: Int? = null,
    val lastSyncTimeMillis: Long? = null,
    val requiresAuthorization: Boolean = false,
    val authorizationStatusText: String = "",
    val errorMessage: String? = null,
    val type: WearableDeviceType = WearableDeviceType.SMARTWATCH,
    val connectionState: WearableConnectionState = connectionStatus.toWearableConnectionState(),
    val rssi: Int? = null,
    val isRemembered: Boolean = false,
    val dataSource: WearableDataSource = WearableDataSource.BLE_GATT
)

/**
 * Discovered BLE peripheral advertising nearby.
 */
data class DiscoveredBleDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val type: WearableDeviceType,
    val advertisedServiceUuids: List<String> = emptyList(),
    val brand: WearableBrand = WearableBrand.GENERIC_BLE,
    val isConnectable: Boolean = true
)

/**
 * Raw 3-axis Accelerometer sensor reading.
 */
data class AccelerometerReading(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Raw 3-axis Gyroscope sensor reading.
 */
data class GyroscopeReading(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Heart-rate reading in beats per minute (BPM) with optional BLE contact/RR metrics.
 */
data class HeartRateReading(
    val bpm: Int,
    val accuracy: Int = 3,
    val sensorContactDetected: Boolean? = null,
    val energyExpendedJoules: Int? = null,
    val rrIntervalsMs: List<Int> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * High-precision GPS location reading.
 */
data class GpsLocationReading(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val speedKmh: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Unified motion sensor packet combining accelerometer and gyroscope.
 */
data class MotionReading(
    val accel: AccelerometerReading? = null,
    val gyro: GyroscopeReading? = null,
    val isPhoneFallback: Boolean = false
)

/**
 * Host device compatibility and setup check result.
 */
data class ProviderAvailability(
    val isSupported: Boolean,
    val statusMessage: String,
    val missingRequirements: List<String> = emptyList(),
    val setupActionNeeded: String? = null
)
