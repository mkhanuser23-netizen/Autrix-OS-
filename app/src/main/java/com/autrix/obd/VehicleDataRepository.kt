package com.autrix.obd

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import com.autrix.core.model.DemoVehicle
import com.autrix.core.model.ObdParser
import com.autrix.core.model.ObdPid
import com.autrix.core.model.Reading
import com.autrix.core.model.VehicleDataSource
import com.autrix.core.model.VehicleSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ObdConnection {
    data object Disconnected : ObdConnection
    data class Connecting(val name: String) : ObdConnection
    data class Connected(val name: String) : ObdConnection
    data object Demo : ObdConnection
    data class Failed(val message: String) : ObdConnection
}

data class VehicleState(
    val connection: ObdConnection = ObdConnection.Disconnected,
    val snapshot: VehicleSnapshot = VehicleSnapshot.unavailable("No adapter connected"),
)

data class PairedAdapter(val name: String, val address: String)

interface VehicleSource {
    val state: StateFlow<VehicleState>
    fun needsBluetoothPermission(): Boolean
    fun pairedAdapters(): List<PairedAdapter>
    fun connect(adapter: PairedAdapter)
    fun startDemo()
    fun stop()
    fun readTroubleCodes()
}

object NoVehicle : VehicleSource {
    override val state: StateFlow<VehicleState> = MutableStateFlow(VehicleState())
    override fun needsBluetoothPermission() = false
    override fun pairedAdapters() = emptyList<PairedAdapter>()
    override fun connect(adapter: PairedAdapter) = Unit
    override fun startDemo() = Unit
    override fun stop() = Unit
    override fun readTroubleCodes() = Unit
}

val LocalVehicle = staticCompositionLocalOf<VehicleSource> { NoVehicle }

private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

/**
 * Read-only OBD-II data over a paired Bluetooth ELM327 adapter, or clearly labelled demo data.
 * Values that the car does not report are Unavailable, never estimated.
 */
@Singleton
class VehicleDataRepository @Inject constructor(@ApplicationContext private val context: Context) : VehicleSource {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(VehicleState())
    override val state: StateFlow<VehicleState> = _state.asStateFlow()
    private var job: Job? = null
    private var socket: BluetoothSocket? = null
    private var client: Elm327Client? = null
    private val lock = Mutex()

    override fun needsBluetoothPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    override fun pairedAdapters(): List<PairedAdapter> {
        if (needsBluetoothPermission()) return emptyList()
        return try {
            val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
            adapter.bondedDevices.orEmpty()
                .map { PairedAdapter(it.name ?: it.address, it.address) }
                .sortedByDescending { looksLikeObd(it.name) }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    private fun looksLikeObd(name: String) = listOf("OBD", "ELM", "VLINK", "V-LINK", "OBDII", "VGATE").any { name.uppercase().contains(it) }

    override fun startDemo() {
        stop()
        _state.value = VehicleState(ObdConnection.Demo, DemoVehicle.snapshot(System.currentTimeMillis()))
        job = scope.launch {
            while (isActive) {
                _state.value = VehicleState(ObdConnection.Demo, DemoVehicle.snapshot(System.currentTimeMillis()))
                delay(250)
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun connect(adapter: PairedAdapter) {
        stop()
        _state.value = VehicleState(ObdConnection.Connecting(adapter.name))
        job = scope.launch {
            try {
                val device = context.getSystemService(BluetoothManager::class.java)!!.adapter.getRemoteDevice(adapter.address)
                val s = device.createRfcommSocketToServiceRecord(SPP)
                socket = s
                s.connect()
                val c = Elm327Client(s.inputStream, s.outputStream)
                c.initialize()
                client = c
                var codes: Reading<List<String>> = Reading.Unavailable("Not read yet")
                while (isActive) {
                    val values = lock.withLock {
                        ObdPid.entries.associateWith { pid ->
                            val v = runCatching { ObdParser.parse(pid, c.send(pid.command)) }.getOrNull()
                            if (v != null) Reading.Live(v, System.currentTimeMillis()) else Reading.Unavailable("The car did not report this")
                        }
                    }
                    val volts = lock.withLock { runCatching { ObdParser.parseVoltage(c.send("ATRV")) }.getOrNull() }
                    _state.value.takeIf { it.connection is ObdConnection.Connected }?.let { codes = it.snapshot.troubleCodes }
                    _state.value = VehicleState(
                        ObdConnection.Connected(adapter.name),
                        VehicleSnapshot(
                            VehicleDataSource.LIVE,
                            values,
                            volts?.let { Reading.Live(it, System.currentTimeMillis()) } ?: Reading.Unavailable("Not reported"),
                            codes,
                        ),
                    )
                    delay(400)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: SecurityException) {
                _state.value = VehicleState(ObdConnection.Failed("Bluetooth permission is needed to connect."))
            } catch (e: Exception) {
                _state.value = VehicleState(ObdConnection.Failed("Could not talk to ${adapter.name}. Check the ignition is on and the adapter is plugged in."))
            } finally {
                closeSocket()
            }
        }
    }

    override fun readTroubleCodes() {
        val c = client ?: return
        scope.launch {
            val codes = lock.withLock { runCatching { ObdParser.parseDtcs(c.send("03", 5_000)) }.getOrNull() }
            val reading: Reading<List<String>> = codes?.let { Reading.Live(it, System.currentTimeMillis()) } ?: Reading.Unavailable("The car did not answer")
            val s = _state.value
            if (s.connection is ObdConnection.Connected) _state.value = s.copy(snapshot = s.snapshot.copy(troubleCodes = reading))
        }
    }

    private fun closeSocket() {
        runCatching { socket?.close() }
        socket = null
        client = null
    }

    override fun stop() {
        job?.cancel()
        job = null
        closeSocket()
        _state.value = VehicleState()
    }
}
