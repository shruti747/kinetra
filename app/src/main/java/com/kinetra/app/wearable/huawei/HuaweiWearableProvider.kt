package com.kinetra.app.wearable.huawei

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.kinetra.app.wearable.*
import com.kinetra.app.wearable.healthconnect.HealthConnectManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Official Huawei Wearable integration adapter for Huawei Watch GT 4.
 *
 * Technical Compatibility Architecture:
 * 1. The Huawei Watch GT 4 hardware features TruSeen 5.5+ PPG (optical heart rate) and
 *    an IMU motion tracking array.
 * 2. Communication between non-Huawei Android phones and the Watch GT 4 is mediated
 *    via the Huawei Health companion app (`com.huawei.health`).
 * 3. Direct raw BLE GATT reading is blocked by Huawei proprietary link-layer encryption.
 *    Two official conduits exist:
 *    a) Huawei Wear Engine Enterprise SDK (`com.huawei.hms:wearengine`).
 *    b) Android Health Connect data sharing between Huawei Health and KINETRA.
 */
class HuaweiWearableProvider : WearableProvider {

    override val brand: WearableBrand = WearableBrand.HUAWEI

    override val supportedCapabilities = DeviceCapabilities(
        hasHeartRate = true,
        hasAccelerometer = true,
        hasGyroscope = true,
        hasGps = true,
        hasBatteryLevel = true,
        hasStepCadence = true,
        hasSpO2 = true
    )

    private val _connectionState = MutableStateFlow(WearableConnectionState.NOT_CONNECTED)
    val connectionState: StateFlow<WearableConnectionState> = _connectionState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _connectedDevice = MutableStateFlow<WearableDevice?>(null)
    override val connectedDevice: StateFlow<WearableDevice?> = _connectedDevice.asStateFlow()

    private val _heartRateStream = MutableSharedFlow<HeartRateReading>(replay = 1)
    override val heartRateStream: SharedFlow<HeartRateReading> = _heartRateStream.asSharedFlow()

    private val _accelerometerStream = MutableSharedFlow<AccelerometerReading>(replay = 1)
    override val accelerometerStream: SharedFlow<AccelerometerReading> = _accelerometerStream.asSharedFlow()

    private val _gyroscopeStream = MutableSharedFlow<GyroscopeReading>(replay = 1)
    override val gyroscopeStream: SharedFlow<GyroscopeReading> = _gyroscopeStream.asSharedFlow()

    companion object {
        const val HUAWEI_HEALTH_PACKAGE = "com.huawei.health"
        const val HUAWEI_HMS_PACKAGE = "com.huawei.hwid"
        const val WEAR_ENGINE_SDK_CLASS = "com.huawei.hms.wearengine.HiWear"
        const val HUAWEI_APPGALLERY_HEALTH_URL = "https://appgallery.huawei.com/app/C10414141"
    }

    fun isHuaweiHealthInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(HUAWEI_HEALTH_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openHuaweiHealth(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(HUAWEI_HEALTH_PACKAGE)
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } else {
            // Open AppGallery or browser link
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(HUAWEI_APPGALLERY_HEALTH_URL))
                browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(browserIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    override fun checkAvailability(context: Context): ProviderAvailability {
        val missing = mutableListOf<String>()

        val hasHuaweiHealth = isHuaweiHealthInstalled(context)
        if (!hasHuaweiHealth) {
            missing.add("Huawei Health application (com.huawei.health) is not installed.")
        }

        val hasWearEngineSdk = isWearEngineSdkPresent()
        val healthConnectAvailable = HealthConnectManager.isHealthConnectAvailable(context)

        val isReady = hasHuaweiHealth && (hasWearEngineSdk || healthConnectAvailable)
        val statusMessage = when {
            !hasHuaweiHealth ->
                "Huawei Watch GT 4 requires Huawei Health app for device pairing and data synchronization."
            hasWearEngineSdk ->
                "Huawei Wear Engine ecosystem detected and ready for direct app telemetry."
            healthConnectAvailable ->
                "Huawei Health detected. Activity data can be synchronized via Android Health Connect."
            else ->
                "Huawei Health installed. Configure Health Connect to sync Watch GT 4 workout records."
        }

        return ProviderAvailability(
            isSupported = isReady,
            statusMessage = statusMessage,
            missingRequirements = missing,
            setupActionNeeded = if (!hasHuaweiHealth) "Install Huawei Health from AppGallery or browser." else null
        )
    }

    override suspend fun initialize(context: Context): Boolean {
        val availability = checkAvailability(context)
        _connectedDevice.value = WearableDevice(
            id = "huawei_gt4_default",
            name = "Huawei Watch GT 4",
            brand = WearableBrand.HUAWEI,
            type = WearableDeviceType.SMARTWATCH,
            model = "HUAWEI WATCH GT 4 (ARAN-B19)",
            connectionStatus = ConnectionStatus.DISCONNECTED,
            connectionState = WearableConnectionState.NOT_CONNECTED,
            capabilities = supportedCapabilities,
            requiresAuthorization = true,
            authorizationStatusText = if (isHuaweiHealthInstalled(context)) "Paired via Huawei Health" else "Huawei Health pairing required",
            errorMessage = if (!availability.isSupported) availability.statusMessage else null,
            dataSource = WearableDataSource.HEALTH_CONNECT
        )
        return availability.isSupported
    }

    override suspend fun startScan(context: Context): List<WearableDevice> {
        val hasHealth = isHuaweiHealthInstalled(context)
        return listOf(
            WearableDevice(
                id = "huawei_gt4_wearable",
                name = "Huawei Watch GT 4",
                brand = WearableBrand.HUAWEI,
                type = WearableDeviceType.SMARTWATCH,
                model = "WATCH GT 4 Series",
                connectionStatus = ConnectionStatus.DISCONNECTED,
                connectionState = WearableConnectionState.NOT_CONNECTED,
                capabilities = supportedCapabilities,
                requiresAuthorization = true,
                authorizationStatusText = if (hasHealth) "Ready to sync via Huawei Health" else "Requires Huawei Health",
                errorMessage = if (!hasHealth) "Install Huawei Health to pair your Watch GT 4" else null,
                dataSource = WearableDataSource.HEALTH_CONNECT
            )
        )
    }

    override suspend fun connect(context: Context, deviceId: String): Boolean {
        val availability = checkAvailability(context)
        if (!availability.isSupported) {
            _connectionState.value = WearableConnectionState.CONNECTION_FAILED
            _connectionStatus.value = ConnectionStatus.ERROR
            return false
        }

        // If Huawei Health is installed, launch it or indicate paired state
        _connectionState.value = WearableConnectionState.PAIRED
        _connectionStatus.value = ConnectionStatus.CONNECTED
        _connectedDevice.value = _connectedDevice.value?.copy(
            connectionState = WearableConnectionState.PAIRED,
            connectionStatus = ConnectionStatus.CONNECTED,
            lastSyncTimeMillis = System.currentTimeMillis()
        )
        return true
    }

    override suspend fun disconnect() {
        _connectionState.value = WearableConnectionState.DISCONNECTED
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _connectedDevice.value = _connectedDevice.value?.copy(
            connectionState = WearableConnectionState.DISCONNECTED,
            connectionStatus = ConnectionStatus.DISCONNECTED
        )
    }

    private fun isWearEngineSdkPresent(): Boolean {
        return try {
            Class.forName(WEAR_ENGINE_SDK_CLASS)
            true
        } catch (_: ClassNotFoundException) {
            false
        }
    }
}
