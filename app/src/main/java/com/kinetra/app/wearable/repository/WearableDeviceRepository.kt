package com.kinetra.app.wearable.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kinetra.app.wearable.WearableConnectionState
import com.kinetra.app.wearable.WearableDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local persistent store for paired, remembered, and previously connected wearable devices.
 */
class WearableDeviceRepository private constructor(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _rememberedDevices = MutableStateFlow<List<WearableDevice>>(loadDevices())
    val rememberedDevices: StateFlow<List<WearableDevice>> = _rememberedDevices.asStateFlow()

    companion object {
        private const val PREFS_NAME = "kinetra_wearable_devices_pref"
        private const val KEY_DEVICES_JSON = "saved_devices_json"
        private const val KEY_LAST_DEVICE_ID = "last_connected_device_id"

        @Volatile
        private var instance: WearableDeviceRepository? = null

        fun getInstance(context: Context): WearableDeviceRepository {
            return instance ?: synchronized(this) {
                instance ?: WearableDeviceRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    private fun loadDevices(): List<WearableDevice> {
        val json = prefs.getString(KEY_DEVICES_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<WearableDevice>>() {}.type
            gson.fromJson<List<WearableDevice>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistDevices(list: List<WearableDevice>) {
        _rememberedDevices.value = list
        try {
            val json = gson.toJson(list)
            prefs.edit().putString(KEY_DEVICES_JSON, json).apply()
        } catch (_: Exception) { }
    }

    /**
     * Saves or updates a device in persistent storage.
     */
    fun saveDevice(device: WearableDevice) {
        val current = _rememberedDevices.value.toMutableList()
        val index = current.indexOfFirst { it.id == device.id }
        val updatedDevice = device.copy(isRemembered = true)

        if (index >= 0) {
            current[index] = updatedDevice
        } else {
            current.add(updatedDevice)
        }
        persistDevices(current)
    }

    /**
     * Updates live connection status or battery level of a remembered device.
     */
    fun updateDeviceStatus(
        deviceId: String,
        connectionState: WearableConnectionState,
        batteryLevel: Int? = null,
        lastSyncMillis: Long? = null
    ) {
        val current = _rememberedDevices.value.toMutableList()
        val index = current.indexOfFirst { it.id == deviceId }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(
                connectionState = connectionState,
                connectionStatus = connectionState.toConnectionStatus(),
                batteryLevel = batteryLevel ?: existing.batteryLevel,
                lastSyncTimeMillis = lastSyncMillis ?: existing.lastSyncTimeMillis
            )
            persistDevices(current)
        }
    }

    /**
     * Permanently forgets and removes a device from local storage.
     */
    fun forgetDevice(deviceId: String) {
        val current = _rememberedDevices.value.toMutableList()
        val removed = current.removeAll { it.id == deviceId }
        if (removed) {
            persistDevices(current)
        }
        if (getLastConnectedDeviceId() == deviceId) {
            setLastConnectedDeviceId(null)
        }
    }

    fun getLastConnectedDeviceId(): String? {
        return prefs.getString(KEY_LAST_DEVICE_ID, null)
    }

    fun setLastConnectedDeviceId(deviceId: String?) {
        prefs.edit().putString(KEY_LAST_DEVICE_ID, deviceId).apply()
    }

    fun clearAllForTesting() {
        prefs.edit().clear().apply()
        _rememberedDevices.value = emptyList()
    }
}
