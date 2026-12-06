package com.autrix.feature.connect

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.connect.BluetoothStatus
import com.autrix.connect.ConnectStatus
import com.autrix.connect.Link
import com.autrix.connect.LocalConnect
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.InfoRow
import com.autrix.core.design.StatusChip

fun ConnectStatus.networkLabel(): String = when (link) {
    Link.WIFI -> if (internet) "Wi‑Fi" else "Wi‑Fi · no internet"
    Link.CELLULAR -> if (internet) "Mobile data" else "Mobile · no internet"
    Link.ETHERNET -> "Ethernet"
    Link.OTHER -> if (internet) "Online" else "Connected · no internet"
    Link.NONE -> "Offline"
}

fun BluetoothStatus.label(): String = when (this) {
    BluetoothStatus.ON -> "On"
    BluetoothStatus.OFF -> "Off"
    BluetoothStatus.UNSUPPORTED -> "Not available on this unit"
    BluetoothStatus.UNKNOWN -> "Unknown"
}

private fun open(context: Context, action: String) {
    try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun ConnectChip(compact: Boolean, onClick: () -> Unit) {
    val c = AutrixTheme.colors
    val s by LocalConnect.current.status.collectAsStateWithLifecycle()
    val online = s.link != Link.NONE
    StatusChip(
        text = if (compact) (if (online) "On" else "Off") else s.networkLabel(),
        icon = if (online) AutrixIcons.Wifi else AutrixIcons.Offline,
        color = if (online && s.internet) c.accent else c.warning,
        onClick = onClick,
    )
}

@Composable
fun ConnectContent() {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    val s by LocalConnect.current.status.collectAsStateWithLifecycle()
    Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("CONNECTION STATUS", style = AutrixType.Label, color = c.muted)
        InfoRow("Network", s.networkLabel())
        InfoRow("Internet", if (s.internet) "Available" else "Not available")
        InfoRow("Bluetooth", s.bluetooth.label())
        Text(
            "AUTRIX shows live status only. Pairing phones and joining Wi‑Fi happen in Android settings.",
            style = AutrixType.BodySmall, color = c.muted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AutrixButton("Wi‑Fi settings", onClick = { open(context, Settings.ACTION_WIFI_SETTINGS) }, primary = false, icon = AutrixIcons.Wifi)
            AutrixButton("Bluetooth settings", onClick = { open(context, Settings.ACTION_BLUETOOTH_SETTINGS) }, primary = false, icon = AutrixIcons.Bluetooth)
        }
    }
}
