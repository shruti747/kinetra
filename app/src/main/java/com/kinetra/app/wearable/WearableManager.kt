package com.kinetra.app.wearable

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.kinetra.app.wearable.amazfit.AmazfitWearableProvider
import com.kinetra.app.wearable.ble.BleFitnessSensorProvider
import com.kinetra.app.wearable.ble.BleScanner
import com.kinetra.app.wearable.fallback.PhoneSensorFallbackProvider
import com.kinetra.app.wearable.garmin.GarminWearableProvider
import com.kinetra.app.wearable.huawei.HuaweiWearableProvider
import com.kinetra.app.wearable.repository.WearableDeviceRepository
import com.kinetra.app.wearable.samsung.SamsungGalaxyWatchProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Central wearable manager and sensor multiplexer.
 *
 * Coordinates multi-brand smartwatches and standard Bluetooth Low Energy (BLE) sensors,
 * handles automatic reconnection with exponential backoff, maintains persistent device
 * state, and feeds normalized telemetry to the tracking engine and UI.
 */
object WearableManager {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    val huaweiProvider = HuaweiWearableProvider()
    val samsungProvider = SamsungGalaxyWatchProvider()
    val garminProvider = GarminWearableProvider()
    val amazfitProvider = AmazfitWearableProvider()
    val bleFitnessProvider = BleFitnessSensorProvider()
    val phoneFallbackProvider = PhoneSensorFallbackProvider()

    var bleScanner: BleScanner? = null
        private set

    var repository: WearableDeviceRepository? = null
        private set

    private val providers = listOf(
        huaweiProvider,
        samsungProvider,
        garminProvider,
        amazfitProvider,
        bleFitnessProvider,
        phoneFallbackProvider
    )

    private val _activeDevice = MutableStateFlow<WearableDevice?>(null)
    val activeDevice: StateFlow<WearableDevice?> = _activeDevice.asStateFlow()

    private val _connectionState = MutableStateFlow(WearableConnectionState.NOT_CONNECTED)
    val connectionState: StateFlow<WearableConnectionState> = _connectionState.asStateFlow()

    private val _isUsingPhoneFallback = MutableStateFlow(true)
    val isUsingPhoneFallback: StateFlow<Boolean> = _isUsingPhoneFallback.asStateFlow()

    private val _currentHeartRate = MutableStateFlow<Int?>(null)
    val currentHeartRate: StateFlow<Int?> = _currentHeartRate.asStateFlow()

    private val _currentMotion = MutableStateFlow<MotionReading?>(null)
    val currentMotion: StateFlow<MotionReading?> = _currentMotion.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<WearableDevice>>(emptyList())
    val scannedDevices: StateFlow<List<WearableDevice>> = _scannedDevices.asStateFlow()

    private val _wearableDisconnectNotice = MutableStateFlow<String?>(null)
    val wearableDisconnectNotice: StateFlow<String?> = _wearableDisconnectNotice.asStateFlow()

    val sourceCoordinator = SensorSourceCoordinator()

    fun dismissWearableNotice() {
        _wearableDisconnectNotice.value = null
    }

    private var currentAccel: AccelerometerReading? = null
    private var currentGyro: GyroscopeReading? = null
    private var isReceiverRegistered = false
    private var appContext: Context? = null

    fun initialize(context: Context) {
        val app = context.applicationContext
        appContext = app

        repository = WearableDeviceRepository.getInstance(app)
        bleScanner = BleScanner(app)

        scope.launch {
            phoneFallbackProvider.initialize(app)
            huaweiProvider.initialize(app)
            bleFitnessProvider.initialize(app)

            // Listen to Phone Fallback motion
            phoneFallbackProvider.accelerometerStream.collect { accel ->
                currentAccel = accel
                if (_isUsingPhoneFallback.value) {
                    _currentMotion.value = MotionReading(accel, currentGyro, isPhoneFallback = true)
                }
            }
        }

        scope.launch {
            phoneFallbackProvider.gyroscopeStream.collect { gyro ->
                currentGyro = gyro
                if (_isUsingPhoneFallback.value) {
                    _currentMotion.value = MotionReading(currentAccel, gyro, isPhoneFallback = true)
                }
            }
        }

        // Listen to Huawei heart rate stream
        scope.launch {
            huaweiProvider.heartRateStream.collect { hr ->
                if (!_isUsingPhoneFallback.value && _activeDevice.value?.brand == WearableBrand.HUAWEI) {
                    _currentHeartRate.value = hr.bpm
                }
            }
        }

        // Listen to Standard BLE Fitness Sensor heart rate stream
        scope.launch {
            bleFitnessProvider.heartRateStream.collect { hr ->
                if (_activeDevice.value?.brand == WearableBrand.GENERIC_BLE) {
                    val nowMs = android.os.SystemClock.elapsedRealtime()
                    val wasFallback = _isUsingPhoneFallback.value
                    sourceCoordinator.onWatchHeartRateSample(hr.bpm, nowMs)
                    if (sourceCoordinator.isWatchHeartRateFresh(nowMs)) {
                        _currentHeartRate.value = hr.bpm
                        _isUsingPhoneFallback.value = false
                        if (wasFallback) {
                            _wearableDisconnectNotice.value = sourceCoordinator.getTelemetry(0, nowMs).bannerText
                        }
                    }
                }
            }
        }

        // Periodically expire stale live HR readings so old BPM never lingers if watch stops streaming
        scope.launch {
            while (true) {
                kotlinx.coroutines.delay(3_000L)
                if (_currentHeartRate.value != null &&
                    _activeDevice.value?.brand == WearableBrand.GENERIC_BLE &&
                    !sourceCoordinator.isWatchHeartRateFresh(android.os.SystemClock.elapsedRealtime())
                ) {
                    _currentHeartRate.value = null
                    _isUsingPhoneFallback.value = true
                    _wearableDisconnectNotice.value = "Watch disconnected – Phone fallback active"
                }
            }
        }

        // Sync BLE provider connection state
        scope.launch {
            bleFitnessProvider.connectedDevice.collect { dev ->
                if (dev != null && _activeDevice.value?.brand == WearableBrand.GENERIC_BLE) {
                    val nowMs = android.os.SystemClock.elapsedRealtime()
                    _activeDevice.value = dev
                    _connectionState.value = dev.connectionState
                    sourceCoordinator.onWatchConnectionStateChanged(dev.name, dev.connectionState, nowMs)
                    repository?.updateDeviceStatus(
                        dev.id,
                        dev.connectionState,
                        dev.batteryLevel,
                        dev.lastSyncTimeMillis
                    )
                    if (dev.connectionState == WearableConnectionState.DISCONNECTED ||
                        dev.connectionState == WearableConnectionState.NOT_CONNECTED ||
                        dev.connectionState == WearableConnectionState.CONNECTION_FAILED ||
                        dev.connectionState == WearableConnectionState.RECONNECTING
                    ) {
                        _currentHeartRate.value = null
                        if (!_isUsingPhoneFallback.value) {
                            _isUsingPhoneFallback.value = true
                            _wearableDisconnectNotice.value = "Watch disconnected – Phone fallback active"
                        }
                    } else if (dev.connectionState == WearableConnectionState.CONNECTED) {
                        // Stay in fallback until fresh valid watch telemetry arrives (WATCH_CONNECTED -> WATCH_PRIMARY)
                        if (sourceCoordinator.isWatchPrimary(nowMs)) {
                            _isUsingPhoneFallback.value = false
                        }
                    }
                }
            }
        }

        // Listen to Bluetooth Hardware state changes
        registerBluetoothStateReceiver(app)

        // Set initial device to Phone Fallback
        _activeDevice.value = phoneFallbackProvider.connectedDevice.value
        _connectionState.value = WearableConnectionState.CONNECTED
        _isUsingPhoneFallback.value = true
    }

    private fun registerBluetoothStateReceiver(context: Context) {
        if (isReceiverRegistered) return
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        try {
            context.registerReceiver(bluetoothStateReceiver, filter)
            isReceiverRegistered = true
        } catch (_: Exception) { }
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                when (state) {
                    BluetoothAdapter.STATE_OFF -> {
                        // Bluetooth switched off: gracefully handle disconnect without crashing workouts
                        if (!_isUsingPhoneFallback.value) {
                            _currentHeartRate.value = null
                            _isUsingPhoneFallback.value = true
                            _connectionState.value = WearableConnectionState.DISCONNECTED
                            _wearableDisconnectNotice.value = "Bluetooth turned off — continuing with Phone GPS"
                            _activeDevice.value = _activeDevice.value?.copy(
                                connectionState = WearableConnectionState.DISCONNECTED,
                                connectionStatus = ConnectionStatus.DISCONNECTED
                            )
                        }
                    }
                    BluetoothAdapter.STATE_ON -> {
                        // Bluetooth switched on: attempt reconnection to remembered device if applicable
                        appContext?.let { ctx ->
                            attemptAutoReconnection(ctx)
                        }
                    }
                }
            }
        }
    }

    fun attemptAutoReconnection(context: Context) {
        val repo = repository ?: return
        val lastId = repo.getLastConnectedDeviceId() ?: return
        val remembered = repo.rememberedDevices.value.firstOrNull { it.id == lastId } ?: return

        scope.launch {
            if (_isUsingPhoneFallback.value || _connectionState.value == WearableConnectionState.DISCONNECTED) {
                connectDevice(context, remembered)
            }
        }
    }

    suspend fun scanAllDevices(context: Context): List<WearableDevice> {
        val results = mutableListOf<WearableDevice>()
        for (p in providers) {
            results.addAll(p.startScan(context))
        }
        _scannedDevices.value = results
        return results
    }

    suspend fun connectDevice(context: Context, device: WearableDevice): Boolean {
        _connectionState.value = WearableConnectionState.CONNECTING

        return when (device.brand) {
            WearableBrand.GENERIC_BLE -> {
                val success = bleFitnessProvider.connect(context, device.id)
                if (success) {
                    val connected = bleFitnessProvider.connectedDevice.value ?: device
                    _activeDevice.value = connected
                    _connectionState.value = WearableConnectionState.CONNECTED
                    _isUsingPhoneFallback.value = false
                    repository?.saveDevice(connected)
                    repository?.setLastConnectedDeviceId(connected.id)
                } else {
                    _connectionState.value = WearableConnectionState.CONNECTION_FAILED
                }
                success
            }
            WearableBrand.HUAWEI -> {
                val success = huaweiProvider.connect(context, device.id)
                if (success) {
                    val connected = huaweiProvider.connectedDevice.value ?: device
                    _activeDevice.value = connected
                    _connectionState.value = WearableConnectionState.PAIRED
                    _isUsingPhoneFallback.value = false
                    repository?.saveDevice(connected)
                    repository?.setLastConnectedDeviceId(connected.id)
                } else {
                    _connectionState.value = WearableConnectionState.CONNECTION_FAILED
                }
                success
            }
            WearableBrand.PHONE_FALLBACK -> {
                phoneFallbackProvider.connect(context, device.id)
                _activeDevice.value = phoneFallbackProvider.connectedDevice.value
                _connectionState.value = WearableConnectionState.CONNECTED
                _isUsingPhoneFallback.value = true
                _currentHeartRate.value = null
                true
            }
            else -> {
                _connectionState.value = WearableConnectionState.UNSUPPORTED
                false
            }
        }
    }

    suspend fun disconnectDevice() {
        bleFitnessProvider.disconnect()
        huaweiProvider.disconnect()
        samsungProvider.disconnect()
        garminProvider.disconnect()
        amazfitProvider.disconnect()

        val active = _activeDevice.value
        if (active != null) {
            repository?.updateDeviceStatus(active.id, WearableConnectionState.DISCONNECTED)
        }

        // Fallback to phone sensors
        _isUsingPhoneFallback.value = true
        _activeDevice.value = phoneFallbackProvider.connectedDevice.value
        _connectionState.value = WearableConnectionState.CONNECTED
        _currentHeartRate.value = null
    }

    fun forgetDevice(deviceId: String) {
        scope.launch {
            if (_activeDevice.value?.id == deviceId) {
                disconnectDevice()
            }
            repository?.forgetDevice(deviceId)
        }
    }
}
