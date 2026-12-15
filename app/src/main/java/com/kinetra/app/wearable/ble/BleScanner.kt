package com.kinetra.app.wearable.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.kinetra.app.wearable.DiscoveredBleDevice
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Native Android Bluetooth Low Energy (BLE) scanner.
 *
 * Implements user-initiated discovery sessions with explicit runtime permission checks,
 * battery-safe automatic timeouts, and automatic deduplication of detected peripherals.
 */
class BleScanner(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private var scanner: BluetoothLeScanner? = null
    private var scanJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredBleDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredBleDevice>> = _discoveredDevices.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result ?: return
            val device = result.device ?: return
            val address = device.address ?: return

            // Prefer advertised local name over cached device.name
            val name = result.scanRecord?.deviceName ?: device.name

            // Ignore unnamed anonymous devices unless they advertise health services
            val advertisedUuids = result.scanRecord?.serviceUuids?.map { it.uuid.toString() } ?: emptyList()
            if (name.isNullOrBlank() && advertisedUuids.isEmpty()) {
                return
            }

            val displayName = if (!name.isNullOrBlank()) name else "Fitness Device (${address.takeLast(5)})"
            val type = BleDeviceClassifier.classifyType(displayName, advertisedUuids)
            val brand = BleDeviceClassifier.classifyBrand(displayName)

            val discovered = DiscoveredBleDevice(
                address = address,
                name = displayName,
                rssi = result.rssi,
                type = type,
                advertisedServiceUuids = advertisedUuids,
                brand = brand,
                isConnectable = result.isConnectable
            )

            // Update or add device in list
            val currentList = _discoveredDevices.value.toMutableList()
            val existingIndex = currentList.indexOfFirst { it.address == address }
            if (existingIndex >= 0) {
                currentList[existingIndex] = discovered
            } else {
                currentList.add(discovered)
            }

            // Sort by signal strength (RSSI)
            _discoveredDevices.value = currentList.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            _errorMessage.value = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "Scan already in progress."
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "App registration failed. Please toggle Bluetooth."
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE scan unsupported on this device."
                SCAN_FAILED_INTERNAL_ERROR -> "Internal Bluetooth hardware error."
                else -> "Bluetooth discovery failed (code $errorCode)."
            }
        }
    }

    /**
     * Initiates a time-bounded BLE discovery session.
     */
    @SuppressLint("MissingPermission")
    fun startScan(timeoutSeconds: Int = 20): Boolean {
        if (_isScanning.value) return true

        if (!isBluetoothSupported()) {
            _errorMessage.value = "Bluetooth is not supported on this device."
            return false
        }

        if (!isBluetoothEnabled()) {
            _errorMessage.value = "Bluetooth is turned off. Please turn on Bluetooth to scan."
            return false
        }

        if (!hasScanPermission()) {
            _errorMessage.value = "Bluetooth scan permission has not been granted."
            return false
        }

        scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner == null) {
            _errorMessage.value = "Unable to obtain Bluetooth LE scanner."
            return false
        }

        _errorMessage.value = null
        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        return try {
            scanner?.startScan(null, settings, scanCallback)

            // Safety timeout to prevent battery drain
            scanJob?.cancel()
            scanJob = scope.launch {
                delay(timeoutSeconds * 1000L)
                stopScan()
            }
            true
        } catch (e: Exception) {
            _isScanning.value = false
            _errorMessage.value = "Failed to start BLE scan: ${e.message}"
            false
        }
    }

    /**
     * Halts any active BLE discovery session.
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!_isScanning.value) return
        scanJob?.cancel()
        scanJob = null

        if (hasScanPermission()) {
            try {
                scanner?.stopScan(scanCallback)
            } catch (_: Exception) { }
        }
        _isScanning.value = false
    }

    fun clearDevices() {
        _discoveredDevices.value = emptyList()
    }
}
