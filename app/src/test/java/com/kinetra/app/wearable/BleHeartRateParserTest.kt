package com.kinetra.app.wearable

import com.kinetra.app.wearable.ble.BleHeartRateParser
import org.junit.Assert.*
import org.junit.Test

class BleHeartRateParserTest {

    @Test
    fun parseHeartRate_uint8_validBpm() {
        // Flag 0x00: Format UINT8, contact unsupported, energy not present, RR not present
        // Value: 75 BPM (0x4B)
        val packet = byteArrayOf(0x00.toByte(), 75.toByte())
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(75, reading!!.bpm)
        assertNull(reading.sensorContactDetected)
        assertNull(reading.energyExpendedJoules)
        assertTrue(reading.rrIntervalsMs.isEmpty())
    }

    @Test
    fun parseHeartRate_uint16_validBpm() {
        // Flag 0x01: Format UINT16 (bit 0 = 1)
        // Value: 300 BPM (0x012C -> low byte 0x2C=44, high byte 0x01=1)
        val packet = byteArrayOf(0x01.toByte(), 0x2C.toByte(), 0x01.toByte())
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(300, reading!!.bpm)
    }

    @Test
    fun parseHeartRate_sensorContactDetected_true() {
        // Flag: bit 0=0 (UINT8), bit 1=1 (contact feature supported), bit 2=1 (contact detected) -> flags = 0x06
        val packet = byteArrayOf(0x06.toByte(), 142.toByte())
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(142, reading!!.bpm)
        assertEquals(true, reading.sensorContactDetected)
        assertEquals(3, reading.accuracy)
    }

    @Test
    fun parseHeartRate_sensorContactDetected_false() {
        // Flag: bit 0=0 (UINT8), bit 1=1 (contact feature supported), bit 2=0 (contact NOT detected) -> flags = 0x02
        val packet = byteArrayOf(0x02.toByte(), 120.toByte())
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(120, reading!!.bpm)
        assertEquals(false, reading.sensorContactDetected)
        assertEquals(1, reading.accuracy)
    }

    @Test
    fun parseHeartRate_withEnergyExpended() {
        // Flag: bit 0=0 (UINT8), bit 3=1 (Energy Expended present = 0x08)
        // HR = 150 BPM, Energy = 25 kJ (0x0019 -> low 0x19=25, high 0x00)
        val packet = byteArrayOf(0x08.toByte(), 150.toByte(), 0x19.toByte(), 0x00.toByte())
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(150, reading!!.bpm)
        // 25 kJ = 25,000 Joules
        assertEquals(25000, reading.energyExpendedJoules)
    }

    @Test
    fun parseHeartRate_withRrIntervals() {
        // Flag: bit 0=0 (UINT8), bit 4=1 (RR-Interval present = 0x10)
        // HR = 60 BPM
        // RR1 = 1024 ticks (1.000s = 1000ms) -> low=0x00, high=0x04 (1024)
        val packet = byteArrayOf(
            0x10.toByte(),
            60.toByte(),
            0x00.toByte(),
            0x04.toByte()
        )
        val reading = BleHeartRateParser.parseHeartRateMeasurement(packet)

        assertNotNull(reading)
        assertEquals(60, reading!!.bpm)
        assertEquals(1, reading.rrIntervalsMs.size)
        assertEquals(1000, reading.rrIntervalsMs[0])
    }

    @Test
    fun parseHeartRate_emptyOrCorrupted_returnsNull() {
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(null))
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf()))
        // Only 1 byte flag for UINT16 expects at least 3 bytes
        assertNull(BleHeartRateParser.parseHeartRateMeasurement(byteArrayOf(0x01.toByte())))
    }

    @Test
    fun parseBatteryLevel_validValues() {
        assertEquals(85, BleHeartRateParser.parseBatteryLevel(byteArrayOf(85.toByte())))
        assertEquals(0, BleHeartRateParser.parseBatteryLevel(byteArrayOf(0.toByte())))
        assertEquals(100, BleHeartRateParser.parseBatteryLevel(byteArrayOf(100.toByte())))
    }

    @Test
    fun parseBatteryLevel_nullOrEmpty() {
        assertNull(BleHeartRateParser.parseBatteryLevel(null))
        assertNull(BleHeartRateParser.parseBatteryLevel(byteArrayOf()))
    }

    @Test
    fun parseBodySensorLocation_mappings() {
        assertEquals("Chest", BleHeartRateParser.parseBodySensorLocation(byteArrayOf(1.toByte())))
        assertEquals("Wrist", BleHeartRateParser.parseBodySensorLocation(byteArrayOf(2.toByte())))
        assertEquals("Finger", BleHeartRateParser.parseBodySensorLocation(byteArrayOf(3.toByte())))
        assertEquals("Other", BleHeartRateParser.parseBodySensorLocation(byteArrayOf(0.toByte())))
        assertEquals("Other", BleHeartRateParser.parseBodySensorLocation(null))
    }
}
