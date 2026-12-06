package com.autrix.obd

import com.autrix.core.model.ObdCommandPolicy
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Talks to an ELM327-compatible OBD-II adapter. Every command is checked against [ObdCommandPolicy] first. */
class Elm327Client(private val input: InputStream, private val output: OutputStream) {

    /** Sends one command and returns the reply up to the '>' prompt. Blocking: call from an IO thread. */
    fun send(command: String, timeoutMs: Long = 3_000): String {
        if (!ObdCommandPolicy.isAllowed(command)) {
            throw SecurityException("Blocked \"$command\": AUTRIX only reads from the vehicle")
        }
        output.write((command.trim() + "\r").toByteArray(Charsets.US_ASCII))
        output.flush()
        val reply = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val b = input.read()
                if (b < 0) throw IOException("Adapter closed the connection")
                if (b == '>'.code) return reply.toString()
                reply.append(b.toChar())
            } else {
                Thread.sleep(10)
            }
        }
        throw IOException("Adapter did not answer \"$command\"")
    }

    fun initialize() {
        send("ATZ", 5_000)
        listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0").forEach { send(it) }
    }
}
