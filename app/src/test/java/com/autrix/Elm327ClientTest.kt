package com.autrix

import com.autrix.core.model.ObdParser
import com.autrix.core.model.ObdPid
import com.autrix.obd.Elm327Client
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Elm327ClientTest {
    @Test fun sendsCommandAndReadsUntilPrompt() {
        val out = ByteArrayOutputStream()
        val client = Elm327Client(ByteArrayInputStream("41 0D 3C\r\r>".toByteArray()), out)
        val reply = client.send("010D")
        assertEquals("010D\r", out.toString())
        assertEquals(60.0, ObdParser.parse(ObdPid.SPEED, reply)!!, 0.01)
    }

    @Test fun refusesCommandsThatCouldChangeTheCar() {
        val out = ByteArrayOutputStream()
        val client = Elm327Client(ByteArrayInputStream(ByteArray(0)), out)
        val blocked = runCatching { client.send("04") }.exceptionOrNull()
        assertTrue(blocked is SecurityException)
        assertEquals(0, out.size()) // nothing reached the adapter
    }

    @Test(expected = IOException::class)
    fun timesOutWhenAdapterIsSilent() {
        Elm327Client(ByteArrayInputStream(ByteArray(0)), ByteArrayOutputStream()).send("0100", timeoutMs = 50)
    }
}
