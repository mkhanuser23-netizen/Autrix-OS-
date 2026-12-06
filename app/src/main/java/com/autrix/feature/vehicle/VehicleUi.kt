package com.autrix.feature.vehicle

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.InfoRow
import com.autrix.core.design.PanelHeader
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ObdPid
import com.autrix.core.model.Reading
import com.autrix.core.model.VehicleDataSource
import com.autrix.obd.LocalVehicle
import com.autrix.obd.ObdConnection
import com.autrix.obd.VehicleState

fun Reading<Double>.text(decimals: Int = 0): String = when (this) {
    is Reading.Live -> "%.${decimals}f".format(value)
    is Reading.Demo -> "%.${decimals}f".format(value)
    is Reading.Unavailable -> "—"
}

private fun ObdPid.decimals() = 0

fun ObdConnection.label(): String = when (this) {
    ObdConnection.Disconnected -> "Not connected"
    is ObdConnection.Connecting -> "Connecting to $name…"
    is ObdConnection.Connected -> "Live · $name"
    ObdConnection.Demo -> "Demo data"
    is ObdConnection.Failed -> "Connection failed"
}

/** Always-visible label so demo data can never be mistaken for the real car. */
@Composable
fun SourceBadge(source: VehicleDataSource, short: Boolean = false) {
    val c = AutrixTheme.colors
    val (text, color) = when (source) {
        VehicleDataSource.LIVE -> "LIVE FROM CAR" to c.positive
        VehicleDataSource.DEMO -> (if (short) "DEMO DATA" else "DEMO DATA · NOT YOUR CAR") to c.warning
        VehicleDataSource.NONE -> "NO LIVE DATA" to c.muted
    }
    Text(
        text,
        style = AutrixType.Label,
        color = color,
        modifier = Modifier
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
fun HomeVehiclePanel(drivingMode: DrivingMode, modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    val s by LocalVehicle.current.state.collectAsStateWithLifecycle()
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Vehicle") {
        Column(Modifier.fillMaxSize()) {
            PanelHeader("AUTRIX VEHICLE")
            Spacer(Modifier.height(8.dp))
            val snap = s.snapshot
            if (snap.source == VehicleDataSource.NONE) {
                InfoRow("OBD-II adapter", s.connection.label(), valueColor = if (s.connection is ObdConnection.Failed) c.warning else c.warning)
                InfoRow("Engine data", "No live data", valueColor = c.muted)
            } else {
                SourceBadge(snap.source, short = true)
                Spacer(Modifier.height(6.dp))
                InfoRow("Speed", "${snap.values[ObdPid.SPEED]?.text() ?: "—"} km/h")
                InfoRow("Engine", "${snap.values[ObdPid.RPM]?.text() ?: "—"} rpm")
                InfoRow("Fuel", "${snap.values[ObdPid.FUEL]?.text() ?: "—"} %")
            }
            InfoRow("Mode", if (drivingMode == DrivingMode.DRIVING) "Driving · simplified" else "Parked", valueColor = c.accent)
            Text("Vehicle data is read-only and never invented.", style = AutrixType.Caption.copy(fontWeight = FontWeight.Normal), color = c.muted)
        }
    }
}

@Composable
private fun Gauge(label: String, value: String, unit: String, demo: Boolean, modifier: Modifier) {
    val c = AutrixTheme.colors
    GlassPanel(modifier, contentPadding = 16.dp) {
        Column {
            Text(label.uppercase(), style = AutrixType.Label, color = c.muted, maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = AutrixType.Display.copy(fontSize = 44.sp), color = if (value == "—") c.muted else c.ink)
                Text(" $unit", style = AutrixType.Body, color = c.muted, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (demo) Text("DEMO", style = AutrixType.Label, color = c.warning)
        }
    }
}

@Composable
fun VehicleContent(driving: Boolean, onOpenGarage: () -> Unit) {
    val c = AutrixTheme.colors
    val source = LocalVehicle.current
    val s by source.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionTick by remember { mutableIntStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionTick++ }
    val snap = s.snapshot

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SourceBadge(snap.source)
            Text(s.connection.label(), style = AutrixType.Body, color = c.ink, modifier = Modifier.weight(1f))
            AutrixButton("Garage", onClick = onOpenGarage, primary = false, icon = AutrixIcons.Garage)
        }
        if (s.connection is ObdConnection.Failed) {
            Text((s.connection as ObdConnection.Failed).message, style = AutrixType.BodySmall, color = c.warning)
        }

        BoxWithConstraints {
            val columns = if (maxWidth > 900.dp) 3 else 2
            val gauges = listOf(ObdPid.SPEED, ObdPid.RPM, ObdPid.FUEL, ObdPid.COOLANT, ObdPid.LOAD, ObdPid.INTAKE)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                gauges.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { pid ->
                            val r = snap.values[pid] ?: Reading.Unavailable("—")
                            Gauge(pid.label, r.text(pid.decimals()), pid.unit, r is Reading.Demo, Modifier.weight(1f))
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        InfoRow("Battery", snap.batteryVolts.text(1).let { if (it == "—") it else "$it V" })

        // Diagnostics: read-only. AUTRIX cannot clear codes.
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelHeader("DIAGNOSTICS", trailing = "READ-ONLY")
                when (val codes = snap.troubleCodes) {
                    is Reading.Live -> Text(if (codes.value.isEmpty()) "No stored trouble codes." else codes.value.joinToString("  "), style = AutrixType.Title, color = if (codes.value.isEmpty()) c.positive else c.warning)
                    is Reading.Demo -> Text("Demo: no trouble codes.", style = AutrixType.Body, color = c.muted)
                    is Reading.Unavailable -> Text(codes.reason, style = AutrixType.Body, color = c.muted)
                }
                if (s.connection is ObdConnection.Connected) {
                    AutrixButton("Read trouble codes", onClick = source::readTroubleCodes, primary = false)
                }
                Text("AUTRIX reads trouble codes but never clears them or sends commands to the car.", style = AutrixType.Caption, color = c.muted)
            }
        }

        // Adapter management only while parked.
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PanelHeader("OBD-II ADAPTER")
                if (driving) {
                    Text("Connect or change the adapter when parked.", style = AutrixType.Body, color = c.muted)
                    if (s.connection != ObdConnection.Disconnected) AutrixButton("Disconnect", onClick = source::stop, primary = false)
                    return@Column
                }
                val needsPermission = remember(permissionTick) { source.needsBluetoothPermission() }
                if (needsPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Text("Bluetooth permission lets AUTRIX connect to a paired OBD-II adapter. It does not scan for other devices.", style = AutrixType.BodySmall, color = c.muted)
                    AutrixButton("Allow Bluetooth", onClick = { permission.launch(Manifest.permission.BLUETOOTH_CONNECT) }, icon = AutrixIcons.Bluetooth)
                } else {
                    val adapters = remember(permissionTick, s.connection) { source.pairedAdapters() }
                    if (adapters.isEmpty()) Text("No paired Bluetooth devices. Pair your ELM327 adapter in Bluetooth settings first.", style = AutrixType.BodySmall, color = c.muted)
                    adapters.forEach { a ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .background(c.panelStrong, RoundedCornerShape(14.dp))
                                .border(1.dp, c.line, RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button, onClickLabel = "Connect to ${a.name}") { source.connect(a) }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(a.name, style = AutrixType.Body.copy(fontWeight = FontWeight.SemiBold), color = c.ink, modifier = Modifier.weight(1f))
                            Text("Connect", style = AutrixType.BodySmall, color = c.accent)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AutrixButton("Bluetooth settings", onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }, primary = false, icon = AutrixIcons.Bluetooth)
                    if (s.connection == ObdConnection.Demo) {
                        AutrixButton("Stop demo", onClick = source::stop, primary = false)
                    } else if (s.connection == ObdConnection.Disconnected || s.connection is ObdConnection.Failed) {
                        AutrixButton("Try demo data", onClick = source::startDemo, primary = false)
                    } else {
                        AutrixButton("Disconnect", onClick = source::stop, primary = false)
                    }
                }
            }
        }
    }
}
