package com.kinetra.app.ui.devices

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kinetra.app.wearable.*
import com.kinetra.app.wearable.healthconnect.HealthConnectManager
import com.kinetra.app.wearable.healthconnect.HealthConnectRepository
import com.kinetra.app.wearable.healthconnect.HealthConnectStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Comprehensive ViewModel for wearable device pairing, Bluetooth scanning,
 * connection lifecycle management, and Health Connect integration.
 */
class ConnectedDevicesViewModel : ViewModel() {

    val activeDevice: StateFlow<WearableDevice?> = WearableManager.activeDevice
    val connectionState: StateFlow<WearableConnectionState> = WearableManager.connectionState
    val isUsingPhoneFallback: StateFlow<Boolean> = WearableManager.isUsingPhoneFallback
    val currentHeartRate: StateFlow<Int?> = WearableManager.currentHeartRate
    val currentMotion: StateFlow<MotionReading?> = WearableManager.currentMotion

    val rememberedDevices: StateFlow<List<WearableDevice>> =
        WearableManager.repository?.rememberedDevices ?: MutableStateFlow(emptyList())

    val discoveredDevices: StateFlow<List<DiscoveredBleDevice>> =
        WearableManager.bleScanner?.discoveredDevices ?: MutableStateFlow(emptyList())

    val isScanning: StateFlow<Boolean> =
        WearableManager.bleScanner?.isScanning ?: MutableStateFlow(false)

    val scanErrorMessage: StateFlow<String?> =
        WearableManager.bleScanner?.errorMessage ?: MutableStateFlow(null)

    private val _huaweiAvailability = MutableStateFlow<ProviderAvailability?>(null)
    val huaweiAvailability: StateFlow<ProviderAvailability?> = _huaweiAvailability.asStateFlow()

    val healthConnectStatus: StateFlow<HealthConnectStatus?> = HealthConnectRepository.status

    private val _selectedDeviceForDetails = MutableStateFlow<WearableDevice?>(null)
    val selectedDeviceForDetails: StateFlow<WearableDevice?> = _selectedDeviceForDetails.asStateFlow()

    fun checkPrerequisites(context: Context) {
        _huaweiAvailability.value = WearableManager.huaweiProvider.checkAvailability(context)
        viewModelScope.launch {
            HealthConnectRepository.refreshStatus(context)
        }
    }

    fun startBleScan(timeoutSeconds: Int = 20) {
        WearableManager.bleScanner?.startScan(timeoutSeconds)
    }

    fun stopBleScan() {
        WearableManager.bleScanner?.stopScan()
    }

    fun isBluetoothSupported(): Boolean =
        WearableManager.bleScanner?.isBluetoothSupported() == true

    fun isBluetoothEnabled(): Boolean =
        WearableManager.bleScanner?.isBluetoothEnabled() == true

    fun hasScanPermission(): Boolean =
        WearableManager.bleScanner?.hasScanPermission() == true

    fun hasConnectPermission(): Boolean =
        WearableManager.bleScanner?.hasConnectPermission() == true

    fun connectDiscoveredDevice(context: Context, discovered: DiscoveredBleDevice) {
        viewModelScope.launch {
            stopBleScan()
            val device = WearableDevice(
                id = discovered.address,
                name = discovered.name ?: "Bluetooth Device",
                brand = discovered.brand,
                type = discovered.type,
                model = "Bluetooth LE Peripheral",
                capabilities = DeviceCapabilities(
                    hasHeartRate = discovered.advertisedServiceUuids.any { it.contains("180d", ignoreCase = true) },
                    hasBatteryLevel = discovered.advertisedServiceUuids.any { it.contains("180f", ignoreCase = true) }
                ),
                connectionState = WearableConnectionState.CONNECTING,
                connectionStatus = ConnectionStatus.CONNECTING,
                rssi = discovered.rssi,
                dataSource = WearableDataSource.BLE_GATT
            )
            WearableManager.connectDevice(context, device)
        }
    }

    fun connectDevice(context: Context, device: WearableDevice) {
        viewModelScope.launch {
            WearableManager.connectDevice(context, device)
        }
    }

    fun disconnectActiveDevice() {
        viewModelScope.launch {
            WearableManager.disconnectDevice()
        }
    }

    fun forgetDevice(deviceId: String) {
        if (_selectedDeviceForDetails.value?.id == deviceId) {
            _selectedDeviceForDetails.value = null
        }
        WearableManager.forgetDevice(deviceId)
    }

    fun selectDeviceForDetails(device: WearableDevice?) {
        _selectedDeviceForDetails.value = device
    }

    fun openHuaweiHealth(context: Context) {
        WearableManager.huaweiProvider.openHuaweiHealth(context)
    }

    fun openHealthConnectSettings(context: Context) {
        try {
            val intent = HealthConnectManager.createSettingsIntent(context)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) { }
    }
}
