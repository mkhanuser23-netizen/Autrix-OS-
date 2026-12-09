package com.autrix.feature.systems

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.autrix.BuildConfig
import com.autrix.core.design.AutrixButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixSegmented
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.InfoRow
import com.autrix.core.design.ToggleRow
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.RootViewModel

@Composable
fun SystemsContent(preferences: UserPreferences, vm: RootViewModel) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    val parked = preferences.drivingMode == DrivingMode.PARKED
    var confirmReset by remember { mutableStateOf(false) }
    var launcherMessage by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // An update waiting for the driver goes first, so the top-bar Update chip lands right on it.
        val updateState by com.autrix.update.LocalUpdates.current.state.collectAsStateWithLifecycle()
        val updateFirst = updateState.let {
            it is com.autrix.update.UpdateState.Available || it is com.autrix.update.UpdateState.Downloading ||
                it is com.autrix.update.UpdateState.NeedsPermission || it is com.autrix.update.UpdateState.Installing ||
                (it is com.autrix.update.UpdateState.Failed && it.update != null)
        }
        if (updateFirst) {
            Section("UPDATES")
            UpdatesSection(parked)
        }

        Section("THEME")
        AutrixSegmented(
            options = listOf("Night flight", "Day flight", "Automatic"),
            selectedIndex = ThemeMode.entries.indexOf(preferences.themeMode),
            onSelect = { vm.setThemeMode(ThemeMode.entries[it]) },
        )

        Section("ACCENT COLOUR")
        AutrixSegmented(
            options = com.autrix.core.model.AccentColor.entries.map { it.label },
            selectedIndex = com.autrix.core.model.AccentColor.entries.indexOf(preferences.accent),
            onSelect = { vm.setAccent(com.autrix.core.model.AccentColor.entries[it]) },
        )

        Section("WALLPAPER")
        AutrixSegmented(
            options = listOf("Starfield", "Aurora", "Runway"),
            selectedIndex = com.autrix.core.model.Backdrop.entries.indexOf(preferences.backdrop),
            onSelect = { vm.setBackdrop(com.autrix.core.model.Backdrop.entries[it]) },
        )

        Section("DRIVING MODE")
        AutrixSegmented(
            options = listOf("Parked", "Driving"),
            selectedIndex = DrivingMode.entries.indexOf(preferences.drivingMode),
            onSelect = { vm.setDrivingMode(DrivingMode.entries[it]) },
        )
        Text(
            "AUTRIX cannot tell by itself whether the car is moving, so you choose. Driving mode keeps controls simple and locks layout changes.",
            style = AutrixType.Caption, color = c.muted,
        )

        Section("MOTION")
        ToggleRow(
            title = "Reduce motion",
            subtitle = "Instant changes instead of glides. Android's \"Remove animations\" setting is always respected, and low-memory head units use it automatically.",
            checked = preferences.reduceMotion,
            onCheckedChange = vm::setReduceMotion,
        )

        Section("HOME SCREEN PANELS")
        if (!parked) Text("Switch to Parked to change the layout.", style = AutrixType.Caption, color = c.warning)
        DashboardWidget.entries.forEach { w ->
            ToggleRow(
                title = w.title,
                checked = w in preferences.dashboardWidgets,
                enabled = parked,
                onCheckedChange = { vm.toggleWidget(w) },
            )
        }
        if (parked && preferences.dashboardWidgets.size > 1) {
            Section("ORDER ON HOME")
            val order = preferences.dashboardWidgets
            order.forEachIndexed { i, w ->
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("${i + 1}. ${w.title}", style = AutrixType.Body, color = c.ink, modifier = Modifier.weight(1f))
                    AutrixButton("Earlier", onClick = { vm.moveWidget(w, -1) }, primary = false, enabled = i > 0)
                    AutrixButton("Later", onClick = { vm.moveWidget(w, 1) }, primary = false, enabled = i < order.lastIndex)
                }
            }
        }

        Section("LAUNCHER")
        AutrixButton(
            text = "Choose default home app",
            primary = false,
            onClick = {
                launcherMessage = try {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    null
                } catch (e: ActivityNotFoundException) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        "This head unit has no home-app picker. Look for \"Default apps\" in Settings."
                    } catch (e2: ActivityNotFoundException) {
                        "This head unit does not expose Android settings."
                    }
                }
            },
        )
        if (launcherMessage != null) Text(launcherMessage!!, style = AutrixType.Caption, color = c.warning)

        if (!updateFirst) {
            Section("UPDATES")
            UpdatesSection(parked)
        }

        Section("ABOUT AUTRIX")
        InfoRow("Version", BuildConfig.VERSION_NAME)
        InfoRow("Build", if (BuildConfig.DEBUG) "Debug" else "Release")
        InfoRow("Maps", "OpenStreetMap (Phase 3)")
        InfoRow("Tagline", "Inspired by aviation. Engineered for the road.")

        Spacer(Modifier.height(8.dp))
        AutrixButton("Reset preferences", onClick = { confirmReset = true }, primary = false, enabled = parked)
        Spacer(Modifier.height(16.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = c.panelStrong,
            title = { Text("Reset preferences?", color = c.ink) },
            text = { Text("Theme, colours, wallpaper, motion, driving mode and home panels go back to their defaults. Vehicle profiles are kept.", color = c.muted) },
            confirmButton = { TextButton(onClick = { vm.resetPreferences(); confirmReset = false }) { Text("Reset", color = c.accent) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = c.muted) } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = AutrixType.Label, color = AutrixTheme.colors.muted, modifier = Modifier.padding(top = 14.dp))
}

/** Check for, download and install a newer AUTRIX. Installing needs Parked: the launcher restarts. */
@Composable
private fun UpdatesSection(parked: Boolean) {
    val c = AutrixTheme.colors
    val updates = com.autrix.update.LocalUpdates.current
    val state by updates.state.collectAsStateWithLifecycle()
    val time = remember { java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT) }
    val (line, tone) = when (val s = state) {
        com.autrix.update.UpdateState.Idle -> "Version ${BuildConfig.VERSION_NAME}. Tap Check for updates." to c.muted
        com.autrix.update.UpdateState.Checking -> "Checking for a newer version..." to c.muted
        is com.autrix.update.UpdateState.UpToDate -> "Version ${BuildConfig.VERSION_NAME} is the latest (checked ${time.format(java.util.Date(s.checkedAtMillis))})." to c.positive
        is com.autrix.update.UpdateState.Available -> "AUTRIX ${s.update.version} is available (%.1f MB). You have ${BuildConfig.VERSION_NAME}.".format(s.update.sizeBytes / 1_048_576.0) to c.accent
        is com.autrix.update.UpdateState.Downloading -> "Downloading AUTRIX ${s.update.version}: ${(s.fraction * 100).toInt()}%" to c.accent
        is com.autrix.update.UpdateState.NeedsPermission -> "Android needs your OK once: turn on \"Allow from this source\" for AUTRIX, then come back. The update continues by itself." to c.warning
        is com.autrix.update.UpdateState.Installing -> "Android's installer is open: tap Update to finish. AUTRIX restarts as the new version." to c.accent
        is com.autrix.update.UpdateState.Failed -> s.reason to c.warning
    }
    Text(line, style = AutrixType.Body, color = tone)
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        when (state) {
            is com.autrix.update.UpdateState.Available, is com.autrix.update.UpdateState.Failed ->
                if ((state as? com.autrix.update.UpdateState.Failed)?.update != null || state is com.autrix.update.UpdateState.Available) {
                    AutrixButton("Download and install", onClick = updates::downloadAndInstall, enabled = parked, icon = AutrixIcons.Download)
                }
            is com.autrix.update.UpdateState.NeedsPermission -> {
                AutrixButton("Allow installs", onClick = updates::openInstallPermissionSettings, primary = false)
                AutrixButton("Download and install", onClick = updates::downloadAndInstall, enabled = parked, icon = AutrixIcons.Download)
            }
            else -> Unit
        }
        AutrixButton(
            "Check for updates",
            onClick = { updates.check() },
            primary = false,
            enabled = state !is com.autrix.update.UpdateState.Checking && state !is com.autrix.update.UpdateState.Downloading,
        )
    }
    if (!parked && (state is com.autrix.update.UpdateState.Available || state is com.autrix.update.UpdateState.NeedsPermission)) {
        Text("Switch to Parked to install: AUTRIX restarts during an update.", style = AutrixType.Caption, color = c.warning)
    }
    Text(
        "Updates come from AUTRIX's public release page. The file is checked against the release before installing, Android asks you to confirm, and Android only accepts updates signed like the app you have.",
        style = AutrixType.Caption, color = c.muted,
    )
}
