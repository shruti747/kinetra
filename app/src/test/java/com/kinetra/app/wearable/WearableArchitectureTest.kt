package com.kinetra.app.wearable

import com.kinetra.app.wearable.ble.BleDeviceClassifier
import org.junit.Assert.*
import org.junit.Test

class WearableArchitectureTest {

    @Test
    fun bleDeviceClassifier_brandDetection() {
        assertEquals(WearableBrand.HUAWEI, BleDeviceClassifier.classifyBrand("HUAWEI WATCH GT 4"))
        assertEquals(WearableBrand.HUAWEI, BleDeviceClassifier.classifyBrand("Huawei Band 8"))
        assertEquals(WearableBrand.HUAWEI, BleDeviceClassifier.classifyBrand("Honor MagicWatch"))

        assertEquals(WearableBrand.SAMSUNG, BleDeviceClassifier.classifyBrand("Galaxy Watch 6"))
        assertEquals(WearableBrand.SAMSUNG, BleDeviceClassifier.classifyBrand("Samsung Gear S3"))

        assertEquals(WearableBrand.GARMIN, BleDeviceClassifier.classifyBrand("Garmin Forerunner 965"))
        assertEquals(WearableBrand.GARMIN, BleDeviceClassifier.classifyBrand("Garmin Fenix 7"))

        assertEquals(WearableBrand.AMAZFIT, BleDeviceClassifier.classifyBrand("Amazfit GTR 4"))
        assertEquals(WearableBrand.AMAZFIT, BleDeviceClassifier.classifyBrand("Zepp E Circle"))

        assertEquals(WearableBrand.GENERIC_BLE, BleDeviceClassifier.classifyBrand("Polar H10"))
        assertEquals(WearableBrand.GENERIC_BLE, BleDeviceClassifier.classifyBrand("Wahoo TICKR"))
        assertEquals(WearableBrand.GENERIC_BLE, BleDeviceClassifier.classifyBrand(null))
    }

    @Test
    fun bleDeviceClassifier_typeDetection() {
        assertEquals(
            WearableDeviceType.HEART_RATE_MONITOR,
            BleDeviceClassifier.classifyType("Polar H10", listOf("0000180d-0000-1000-8000-00805f9b34fb"))
        )
        assertEquals(
            WearableDeviceType.HEART_RATE_MONITOR,
            BleDeviceClassifier.classifyType("Wahoo TICKR X", emptyList())
        )
        assertEquals(
            WearableDeviceType.HEART_RATE_MONITOR,
            BleDeviceClassifier.classifyType("CooSpo H808S Chest Strap", emptyList())
        )
        assertEquals(
            WearableDeviceType.CYCLING_SENSOR,
            BleDeviceClassifier.classifyType("Magene Speed & Cadence", listOf("00001816-0000-1000-8000-00805f9b34fb"))
        )
        assertEquals(
            WearableDeviceType.SMARTWATCH,
            BleDeviceClassifier.classifyType("HUAWEI WATCH GT 4", listOf("0000180d-0000-1000-8000-00805f9b34fb"))
        )
        assertEquals(
            WearableDeviceType.FITNESS_BAND,
            BleDeviceClassifier.classifyType("Huawei Band 8", emptyList())
        )
    }

    @Test
    fun bleDeviceClassifier_deriveCapabilities() {
        val uuids = listOf(
            "0000180d-0000-1000-8000-00805f9b34fb", // HR
            "0000180f-0000-1000-8000-00805f9b34fb"  // Battery
        )
        val capabilities = BleDeviceClassifier.deriveCapabilities(uuids)

        assertTrue(capabilities.hasHeartRate)
        assertTrue(capabilities.hasBatteryLevel)
        assertFalse(capabilities.hasCyclingCadence)
    }

    @Test
    fun wearableConnectionState_activeAndInProgressStates() {
        assertTrue(WearableConnectionState.CONNECTED.isActivelyConnected)
        assertFalse(WearableConnectionState.CONNECTING.isActivelyConnected)
        assertFalse(WearableConnectionState.DISCONNECTED.isActivelyConnected)

        assertTrue(WearableConnectionState.CONNECTING.isInProgress)
        assertTrue(WearableConnectionState.SEARCHING.isInProgress)
        assertTrue(WearableConnectionState.RECONNECTING.isInProgress)
        assertTrue(WearableConnectionState.PAIRING.isInProgress)
        assertFalse(WearableConnectionState.CONNECTED.isInProgress)
        assertFalse(WearableConnectionState.DISCONNECTED.isInProgress)
    }

    @Test
    fun wearableConnectionState_legacyStatusConversions() {
        assertEquals(ConnectionStatus.CONNECTED, WearableConnectionState.CONNECTED.toConnectionStatus())
        assertEquals(ConnectionStatus.CONNECTING, WearableConnectionState.CONNECTING.toConnectionStatus())
        assertEquals(ConnectionStatus.CONNECTING, WearableConnectionState.RECONNECTING.toConnectionStatus())
        assertEquals(ConnectionStatus.ERROR, WearableConnectionState.CONNECTION_FAILED.toConnectionStatus())
        assertEquals(ConnectionStatus.DISCONNECTED, WearableConnectionState.DISCONNECTED.toConnectionStatus())

        assertEquals(WearableConnectionState.CONNECTED, ConnectionStatus.CONNECTED.toWearableConnectionState())
        assertEquals(WearableConnectionState.CONNECTING, ConnectionStatus.CONNECTING.toWearableConnectionState())
        assertEquals(WearableConnectionState.CONNECTION_FAILED, ConnectionStatus.ERROR.toWearableConnectionState())
        assertEquals(WearableConnectionState.NOT_CONNECTED, ConnectionStatus.DISCONNECTED.toWearableConnectionState())
    }

    @Test
    fun wearableDevice_defaultValuesAndIntegrity() {
        val device = WearableDevice(
            id = "AA:BB:CC:DD:EE:FF",
            name = "Test HRM",
            brand = WearableBrand.GENERIC_BLE
        )

        assertEquals("AA:BB:CC:DD:EE:FF", device.id)
        assertEquals("Test HRM", device.name)
        assertEquals(WearableBrand.GENERIC_BLE, device.brand)
        assertEquals(WearableDeviceType.SMARTWATCH, device.type)
        assertEquals(WearableConnectionState.NOT_CONNECTED, device.connectionState)
        assertNull(device.batteryLevel)
        assertNull(device.lastSyncTimeMillis)
        assertFalse(device.isRemembered)
    }
}
