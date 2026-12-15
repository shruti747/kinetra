package com.kinetra.app.wearable.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Build
import com.kinetra.app.wearable.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Production GATT client implementing standard Bluetooth SIG Fitness Profiles:
 * - Heart Rate Service (0x180D / 0x2A37)
 * - Battery Service (0x180F / 0x2A19)
 * - Device Information Service (0x180A / 0x2A29, 0x2A24)
 *
 * Implements resilient connection management with auto-reconnect backoff,
 * clean teardown, and non-blocking sensor emission.
 */
class BleFitnessSensorProvider : WearableProvider {

    override val brand: WearableBrand = WearableBrand.GENERIC_BLE

    private var _capabilities = DeviceCapabilities(
        hasHeartRate = true,
        hasBatteryLevel = true
    )
    override val supportedCapabilities: DeviceCapabilities
        get() = _capabilities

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

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var bluetoothGatt: BluetoothGatt? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0
    private val maxReconnectAttempts = 3
    private var targetDeviceId: String? = null
    private var applicationContext: Context? = null

    companion object {
        private const val RECONNECT_BASE_DELAY_MS = 2000L
    }

    override fun checkAvailability(context: Context): ProviderAvailability {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter
        val isSupported = adapter != null
        val isEnabled = adapter?.isEnabled == true

        val missing = mutableListOf<String>()
        if (!isSupported) missing.add("Bluetooth hardware is not available on this device.")
        if (!isEnabled) missing.add("Bluetooth is currently disabled.")

        return ProviderAvailability(
            isSupported = isSupported && isEnabled,
            statusMessage = if (isSupported && isEnabled) {
                "Bluetooth Low Energy ready for fitness sensor connections."
            } else {
                "Turn on Bluetooth to connect standard fitness sensors."
            },
            missingRequirements = missing,
            setupActionNeeded = if (!isEnabled) "Turn on Bluetooth in system settings." else null
        )
    }

    override suspend fun initialize(context: Context): Boolean {
        applicationContext = context.applicationContext
        return checkAvailability(context).isSupported
    }

    override suspend fun startScan(context: Context): List<WearableDevice> {
        // Scans are coordinated via BleScanner in WearableManager
        return emptyList()
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect(context: Context, deviceId: String): Boolean {
        applicationContext = context.applicationContext
        targetDeviceId = deviceId
        reconnectAttempts = 0

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bluetoothManager?.adapter ?: return false

        if (!adapter.isEnabled) {
            updateState(WearableConnectionState.CONNECTION_FAILED, "Bluetooth is disabled.")
            return false
        }

        val device = try {
            adapter.getRemoteDevice(deviceId)
        } catch (e: Exception) {
            updateState(WearableConnectionState.CONNECTION_FAILED, "Invalid device address: $deviceId")
            return false
        }

        updateState(WearableConnectionState.CONNECTING)

        // Close any pre-existing GATT connection cleanly
        closeGatt()

        val deviceName = device.name ?: "Bluetooth Fitness Device"
        val initialDevice = WearableDevice(
            id = deviceId,
            name = deviceName,
            brand = BleDeviceClassifier.classifyBrand(deviceName),
            type = BleDeviceClassifier.classifyType(deviceName, emptyList()),
            model = "Standard BLE Profile",
            connectionStatus = ConnectionStatus.CONNECTING,
            connectionState = WearableConnectionState.CONNECTING,
            capabilities = _capabilities,
            dataSource = WearableDataSource.BLE_GATT
        )
        _connectedDevice.value = initialDevice

        return withContext(Dispatchers.Main) {
            try {
                bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    device.connectGatt(
                        context.applicationContext,
                        false,
                        gattCallback,
                        BluetoothDevice.TRANSPORT_LE
                    )
                } else {
                    device.connectGatt(context.applicationContext, false, gattCallback)
                }
                bluetoothGatt != null
            } catch (e: Exception) {
                updateState(WearableConnectionState.CONNECTION_FAILED, e.message)
                false
            }
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
        targetDeviceId = null

        withContext(Dispatchers.IO) {
            try {
                bluetoothGatt?.disconnect()
            } catch (_: Exception) { }
            closeGatt()
        }

        updateState(WearableConnectionState.DISCONNECTED)
    }

    private fun updateState(newState: WearableConnectionState, error: String? = null) {
        _connectionState.value = newState
        _connectionStatus.value = newState.toConnectionStatus()

        val current = _connectedDevice.value
        if (current != null) {
            _connectedDevice.value = current.copy(
                connectionState = newState,
                connectionStatus = newState.toConnectionStatus(),
                errorMessage = error
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        try {
            bluetoothGatt?.close()
        } catch (_: Exception) { }
        bluetoothGatt = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    reconnectAttempts = 0
                    updateState(WearableConnectionState.CONNECTED)
                    _connectedDevice.value = _connectedDevice.value?.copy(
                        lastSyncTimeMillis = System.currentTimeMillis()
                    )
                    // Request high MTU or discover services immediately
                    gatt?.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    closeGatt()
                    if (targetDeviceId != null && reconnectAttempts < maxReconnectAttempts) {
                        // Unexpected disconnect, attempt controlled exponential backoff reconnection
                        scheduleReconnect()
                    } else {
                        updateState(WearableConnectionState.DISCONNECTED)
                    }
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    updateState(WearableConnectionState.CONNECTING)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS || gatt == null) return

            // 1. Subscribe to Heart Rate Measurement if service exists
            val hrService = gatt.getService(BleConstants.HEART_RATE_SERVICE_UUID)
            if (hrService != null) {
                val hrChar = hrService.getCharacteristic(BleConstants.HEART_RATE_MEASUREMENT_CHAR_UUID)
                if (hrChar != null) {
                    gatt.setCharacteristicNotification(hrChar, true)
                    val cccd = hrChar.getDescriptor(BleConstants.CCCD_UUID)
                    if (cccd != null) {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(cccd)
                    }
                }
            }

            // 2. Read Battery Level if Battery Service exists
            scope.launch {
                delay(300) // Small delay between GATT commands for stability
                val batteryService = gatt.getService(BleConstants.BATTERY_SERVICE_UUID)
                val batteryChar = batteryService?.getCharacteristic(BleConstants.BATTERY_LEVEL_CHAR_UUID)
                if (batteryChar != null) {
                    gatt.readCharacteristic(batteryChar)
                }
            }

            // 3. Read Device Information
            scope.launch {
                delay(600)
                val infoService = gatt.getService(BleConstants.DEVICE_INFORMATION_SERVICE_UUID)
                val modelChar = infoService?.getCharacteristic(BleConstants.MODEL_NUMBER_CHAR_UUID)
                if (modelChar != null) {
                    gatt.readCharacteristic(modelChar)
                }
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt?, characteristic: BluetoothGattCharacteristic?) {
            characteristic ?: return
            handleCharacteristicChanged(characteristic.uuid, characteristic.value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicChanged(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic != null) {
                handleCharacteristicRead(characteristic.uuid, characteristic.value)
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleCharacteristicRead(characteristic.uuid, value)
            }
        }
    }

    private fun handleCharacteristicChanged(uuid: java.util.UUID, bytes: ByteArray?) {
        if (uuid == BleConstants.HEART_RATE_MEASUREMENT_CHAR_UUID) {
            val reading = BleHeartRateParser.parseHeartRateMeasurement(bytes)
            if (reading != null) {
                scope.launch {
                    _heartRateStream.emit(reading)
                }
                _connectedDevice.value = _connectedDevice.value?.copy(
                    lastSyncTimeMillis = System.currentTimeMillis()
                )
            }
        }
    }

    private fun handleCharacteristicRead(uuid: java.util.UUID, bytes: ByteArray?) {
        when (uuid) {
            BleConstants.BATTERY_LEVEL_CHAR_UUID -> {
                val level = BleHeartRateParser.parseBatteryLevel(bytes)
                if (level != null) {
                    _connectedDevice.value = _connectedDevice.value?.copy(
                        batteryLevel = level
                    )
                }
            }
            BleConstants.MODEL_NUMBER_CHAR_UUID -> {
                if (bytes != null && bytes.isNotEmpty()) {
                    val modelName = String(bytes, Charsets.UTF_8).trim()
                    if (modelName.isNotBlank()) {
                        _connectedDevice.value = _connectedDevice.value?.copy(
                            model = modelName
                        )
                    }
                }
            }
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectAttempts++
        updateState(WearableConnectionState.RECONNECTING)

        val delayMs = RECONNECT_BASE_DELAY_MS * (1 shl (reconnectAttempts - 1)) // 2s, 4s, 8s exponential backoff

        reconnectJob = scope.launch {
            delay(delayMs)
            val ctx = applicationContext
            val id = targetDeviceId
            if (ctx != null && id != null) {
                connect(ctx, id)
            } else {
                updateState(WearableConnectionState.DISCONNECTED)
            }
        }
    }
}
