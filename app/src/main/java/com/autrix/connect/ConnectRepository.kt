package com.autrix.connect

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Link { WIFI, CELLULAR, ETHERNET, OTHER, NONE }
enum class BluetoothStatus { ON, OFF, UNSUPPORTED, UNKNOWN }

data class ConnectStatus(
    val link: Link = Link.NONE,
    val internet: Boolean = false,
    val bluetooth: BluetoothStatus = BluetoothStatus.UNKNOWN,
)

interface ConnectSource {
    val status: StateFlow<ConnectStatus>
}

object NoConnect : ConnectSource {
    override val status: StateFlow<ConnectStatus> = MutableStateFlow(ConnectStatus())
}

val LocalConnect = staticCompositionLocalOf<ConnectSource> { NoConnect }

fun linkFrom(caps: NetworkCapabilities?): Link = when {
    caps == null -> Link.NONE
    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Link.WIFI
    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Link.CELLULAR
    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Link.ETHERNET
    else -> Link.OTHER
}

/** Live Wi-Fi / mobile data / Bluetooth status. Read-only: AUTRIX never toggles radios itself. */
@Singleton
class ConnectRepository @Inject constructor(@ApplicationContext private val context: Context) : ConnectSource {
    private val _status = MutableStateFlow(ConnectStatus())
    override val status: StateFlow<ConnectStatus> = _status.asStateFlow()
    private var started = false
    private val cm = context.getSystemService(ConnectivityManager::class.java)

    private fun adapter(): BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter

    private fun readBluetooth(): BluetoothStatus {
        val a = adapter() ?: return BluetoothStatus.UNSUPPORTED
        return try {
            if (a.isEnabled) BluetoothStatus.ON else BluetoothStatus.OFF
        } catch (e: SecurityException) {
            BluetoothStatus.UNKNOWN
        }
    }

    private fun readNetwork() {
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        _status.value = _status.value.copy(
            link = linkFrom(caps),
            internet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        )
    }

    fun start() {
        _status.value = _status.value.copy(bluetooth = readBluetooth())
        readNetwork()
        if (started) return
        started = true
        try {
            cm?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    _status.value = _status.value.copy(link = linkFrom(caps), internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                }
                override fun onLost(network: Network) = readNetwork()
            })
        } catch (e: Exception) {
            // Status still refreshes on every resume.
        }
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    _status.value = _status.value.copy(bluetooth = readBluetooth())
                }
            },
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}
