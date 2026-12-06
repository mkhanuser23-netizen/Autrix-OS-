package com.autrix.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdTest {
    @Test fun decodesModeOneReplies() {
        assertEquals(1726.0, ObdParser.parse(ObdPid.RPM, "41 0C 1A F8\r\r>")!!, 0.01)
        assertEquals(88.0, ObdParser.parse(ObdPid.SPEED, "SEARCHING...\r41 0D 58\r>")!!, 0.01)
        assertEquals(10.0, ObdParser.parse(ObdPid.COOLANT, "410532")!!, 0.01)
        assertEquals(100.0, ObdParser.parse(ObdPid.FUEL, "41 2F FF")!!, 0.01)
    }

    @Test fun errorRepliesGiveNoValue() {
        assertNull(ObdParser.parse(ObdPid.RPM, "NO DATA\r>"))
        assertNull(ObdParser.parse(ObdPid.RPM, "?"))
        assertNull(ObdParser.parse(ObdPid.RPM, "41 0C 1A")) // truncated
        assertNull(ObdParser.parse(ObdPid.SPEED, "41 0C 1A F8")) // wrong PID
    }

    @Test fun decodesTroubleCodes() {
        assertEquals(listOf("P0133", "C0300"), ObdParser.parseDtcs("43 01 33 43 00 00 00\r>"))
        assertEquals(emptyList<String>(), ObdParser.parseDtcs("43 00 00 00 00 00 00"))
        assertNull(ObdParser.parseDtcs("UNABLE TO CONNECT"))
        assertEquals(12.6, ObdParser.parseVoltage("12.6V\r>")!!, 0.01)
    }

    @Test fun policyAllowsOnlyReading() {
        assertTrue(ObdCommandPolicy.isAllowed("010C"))
        assertTrue(ObdCommandPolicy.isAllowed("atz"))
        assertTrue(ObdCommandPolicy.isAllowed("03"))
        assertFalse(ObdCommandPolicy.isAllowed("04")) // clear trouble codes
        assertFalse(ObdCommandPolicy.isAllowed("0801")) // on-board control
        assertFalse(ObdCommandPolicy.isAllowed("2F1234")) // input/output control
        assertFalse(ObdCommandPolicy.isAllowed("ATPP 2C SV 01")) // adapter reprogramming
    }

    @Test fun demoDataIsAlwaysLabelledDemo() {
        val s = DemoVehicle.snapshot(12_345)
        assertEquals(VehicleDataSource.DEMO, s.source)
        assertTrue(s.values.values.all { it is Reading.Demo })
        assertTrue(s.batteryVolts is Reading.Demo)
    }
}
