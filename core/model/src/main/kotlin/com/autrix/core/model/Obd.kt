package com.autrix.core.model

import kotlin.math.PI
import kotlin.math.sin

/** Standard OBD-II mode 01 values AUTRIX reads. Formulas from SAE J1979. */
enum class ObdPid(val code: String, val label: String, val unit: String, val bytes: Int, val decode: (IntArray) -> Double) {
    RPM("0C", "Engine speed", "rpm", 2, { (it[0] * 256 + it[1]) / 4.0 }),
    SPEED("0D", "Vehicle speed", "km/h", 1, { it[0].toDouble() }),
    COOLANT("05", "Coolant temperature", "°C", 1, { it[0] - 40.0 }),
    FUEL("2F", "Fuel level", "%", 1, { it[0] * 100.0 / 255.0 }),
    LOAD("04", "Engine load", "%", 1, { it[0] * 100.0 / 255.0 }),
    INTAKE("0F", "Intake air temperature", "°C", 1, { it[0] - 40.0 }),
    ;

    val command: String get() = "01$code"
}

/**
 * AUTRIX only ever reads from the car. Every command sent to an adapter must pass this policy:
 * adapter setup (AT) commands from a fixed list, mode 01 (current data) and mode 03 (stored
 * trouble codes). Anything that could change the vehicle, such as mode 04 (clear codes) or
 * mode 08 (control), is refused.
 */
object ObdCommandPolicy {
    private val atAllowed = setOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0", "ATRV", "ATI", "ATDPN", "ATAT1")
    private val mode01 = Regex("^01[0-9A-F]{2}$")

    fun isAllowed(command: String): Boolean {
        val c = command.trim().uppercase().replace(" ", "")
        return c in atAllowed || mode01.matches(c) || c == "03"
    }
}

object ObdParser {
    private fun clean(raw: String) = raw.uppercase()
        .replace("SEARCHING...", "")
        .replace(">", "")
        .split('\r', '\n')
        .map { it.replace(" ", "").trim() }
        .filter { it.isNotEmpty() }

    private fun isError(line: String) =
        line == "?" || line.startsWith("NODATA") || line.startsWith("UNABLETOCONNECT") ||
            line.startsWith("CANERROR") || line.startsWith("BUSINIT") || line.startsWith("STOPPED") || line.startsWith("ERROR")

    /** Decodes a mode 01 reply, or returns null when the car did not answer with valid data. */
    fun parse(pid: ObdPid, raw: String): Double? {
        val header = "41" + pid.code
        for (line in clean(raw)) {
            if (isError(line)) return null
            val at = line.indexOf(header)
            if (at < 0) continue
            val hex = line.substring(at + header.length)
            if (hex.length < pid.bytes * 2) return null
            val bytes = IntArray(pid.bytes) { i -> hex.substring(i * 2, i * 2 + 2).toIntOrNull(16) ?: return null }
            return pid.decode(bytes)
        }
        return null
    }

    /** Decodes a mode 03 reply into codes like P0133. Returns null on an error reply. */
    fun parseDtcs(raw: String): List<String>? {
        val lines = clean(raw)
        if (lines.isEmpty() || lines.any(::isError)) return null
        val codes = mutableListOf<String>()
        for (line in lines) {
            val at = line.indexOf("43")
            if (at < 0) continue
            val hex = line.substring(at + 2)
            hex.chunked(4).filter { it.length == 4 && it != "0000" }.forEach { chunk ->
                val a = chunk.substring(0, 2).toIntOrNull(16) ?: return@forEach
                val letter = "PCBU"[a shr 6]
                val first = (a shr 4) and 0x3
                codes += "$letter$first${chunk[1]}${chunk.substring(2)}"
            }
        }
        return codes.distinct()
    }

    /** Parses an ATRV reply such as "12.6V". */
    fun parseVoltage(raw: String): Double? =
        clean(raw).firstNotNullOfOrNull { Regex("^(\\d{1,2}\\.\\d)V$").find(it)?.groupValues?.get(1)?.toDoubleOrNull() }
}

enum class VehicleDataSource { NONE, LIVE, DEMO }

data class VehicleSnapshot(
    val source: VehicleDataSource,
    val values: Map<ObdPid, Reading<Double>>,
    val batteryVolts: Reading<Double>,
    val troubleCodes: Reading<List<String>>,
) {
    companion object {
        fun unavailable(reason: String) = VehicleSnapshot(
            VehicleDataSource.NONE,
            ObdPid.entries.associateWith { Reading.Unavailable(reason) },
            Reading.Unavailable(reason),
            Reading.Unavailable(reason),
        )
    }
}

/** Sample data for showing the screens without a car. Every value is a Reading.Demo, so it is always labelled. */
object DemoVehicle {
    fun snapshot(tMillis: Long): VehicleSnapshot {
        val t = tMillis / 1000.0
        val wave = (sin(t * 2 * PI / 40) + 1) / 2 // a 40 s drive cycle
        val speed = 20 + 80 * wave
        val values = mapOf(
            ObdPid.SPEED to speed,
            ObdPid.RPM to 900 + speed * 24 + 150 * sin(t * 1.7),
            ObdPid.COOLANT to 88 + 3 * sin(t / 30),
            ObdPid.FUEL to 62 - (t / 600) % 10,
            ObdPid.LOAD to 18 + 40 * wave,
            ObdPid.INTAKE to 34.0,
        ).mapValues { Reading.Demo(it.value) as Reading<Double> }
        return VehicleSnapshot(VehicleDataSource.DEMO, values, Reading.Demo(14.1), Reading.Demo(emptyList()))
    }
}
