package com.autrix.feature.module

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.model.AutrixModule
import com.autrix.core.model.UserPreferences
import com.autrix.feature.nav.NavContent
import com.autrix.feature.systems.SystemsContent
import com.autrix.ui.PanelTransitionScope
import com.autrix.ui.RootViewModel
import com.autrix.ui.panelKey
import com.autrix.ui.sharedPanel

@Composable
fun ModuleScreen(
    module: AutrixModule,
    preferences: UserPreferences,
    vm: RootViewModel,
    panelScope: PanelTransitionScope?,
    onBack: () -> Unit,
    onOpenModule: (AutrixModule) -> Unit = {},
) {
    val c = AutrixTheme.colors
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp)) {
        GlassPanel(Modifier.fillMaxSize().sharedPanel(panelKey(module.name), panelScope)) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AutrixButton("Home", onClick = onBack, primary = false, icon = AutrixIcons.Back)
                    AutrixIcon(AutrixIcons.forModule(module.name), null, c.accent, size = 26.dp)
                    Text(module.title, style = AutrixType.Label.copy(fontSize = AutrixType.Title.fontSize), color = c.ink)
                }
                Spacer(Modifier.height(20.dp))
                if (module == AutrixModule.SYSTEMS) {
                    SystemsContent(preferences, vm)
                } else if (module == AutrixModule.INTELLIGENCE) {
                    com.autrix.feature.assistant.AssistantContent(
                        driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING,
                        rootVm = vm,
                        onOpenModule = onOpenModule,
                    )
                } else if (module == AutrixModule.VEHICLE) {
                    com.autrix.feature.vehicle.VehicleContent(
                        driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING,
                        onOpenGarage = { onOpenModule(AutrixModule.GARAGE) },
                    )
                } else if (module == AutrixModule.GARAGE) {
                    com.autrix.feature.garage.GarageContent(driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING)
                } else if (module == AutrixModule.WEATHER) {
                    com.autrix.feature.weather.WeatherContent()
                } else if (module == AutrixModule.CONNECT) {
                    com.autrix.feature.connect.ConnectContent()
                } else if (module == AutrixModule.MEDIA) {
                    com.autrix.feature.media.MediaContent()
                } else if (module == AutrixModule.NAV) {
                    NavContent(driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING)
                } else {
                    ModuleIntro(module)
                }
            }
        }
    }
}

/** Honest status for modules scheduled in later phases: what it will do, and when. */
@Composable
private fun ModuleIntro(module: AutrixModule) {
    val c = AutrixTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 700.dp
        val intro: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Text(module.label, style = AutrixType.Headline.copy(fontSize = AutrixType.Display.fontSize * 0.6f), color = c.ink)
                Spacer(Modifier.height(12.dp))
                Text(module.summary, style = AutrixType.Body, color = c.muted)
                Spacer(Modifier.height(20.dp))
                Text("Being built in Phase ${module.phase}", style = AutrixType.Body, color = c.accent)
            }
        }
        val planned: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("PLANNED", style = AutrixType.Label, color = c.muted)
                module.planned.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).padding(0.dp)) {
                            AutrixIcon("M4 12a8 8 0 1 0 16 0 8 8 0 0 0-16 0z", null, c.accent, size = 8.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(item, style = AutrixType.Body, color = c.ink)
                    }
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                intro(Modifier.weight(1f))
                planned(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(28.dp)) {
                intro(Modifier.fillMaxWidth())
                planned(Modifier.fillMaxWidth())
            }
        }
    }
}
