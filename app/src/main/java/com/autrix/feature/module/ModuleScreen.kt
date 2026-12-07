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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.autrix.core.design.AutrixMotion
import kotlinx.coroutines.launch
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
    // Pull the header down to close: the panel follows the finger, then glides home or back into place.
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val drag = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val dismissPx = with(androidx.compose.ui.platform.LocalDensity.current) { 140.dp.toPx() }
    val short = com.autrix.core.design.LocalShortScreen.current
    Box(Modifier.fillMaxSize().padding(horizontal = if (short) 16.dp else 24.dp, vertical = if (short) 4.dp else 8.dp)) {
        GlassPanel(
            contentPadding = if (short) 12.dp else 20.dp,
            modifier = Modifier
                .fillMaxSize()
                .sharedPanel(panelKey(module.name), panelScope)
                .graphicsLayer {
                    val p = (drag.value / (dismissPx * 3)).coerceIn(0f, 1f)
                    translationY = drag.value
                    scaleX = 1f - 0.08f * p
                    scaleY = 1f - 0.08f * p
                    alpha = 1f - 0.3f * p
                },
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                scope.launch { drag.snapTo((drag.value + dy).coerceAtLeast(0f)) }
                            },
                            onDragEnd = {
                                scope.launch {
                                    if (drag.value > dismissPx) onBack()
                                    else drag.animateTo(0f, AutrixMotion.glide(AutrixMotion.STANDARD))
                                }
                            },
                            onDragCancel = { scope.launch { drag.animateTo(0f, AutrixMotion.glide(AutrixMotion.STANDARD)) } },
                        )
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AutrixButton("Home", onClick = onBack, primary = false, icon = AutrixIcons.Back)
                    AutrixIcon(AutrixIcons.forModule(module.name), null, c.accent, size = 26.dp)
                    Text(module.title, style = AutrixType.Label.copy(fontSize = AutrixType.Title.fontSize), color = c.ink)
                }
                Spacer(Modifier.height(if (short) 8.dp else 20.dp))
                if (module == AutrixModule.SYSTEMS) {
                    SystemsContent(preferences, vm)
                } else if (module == AutrixModule.INTELLIGENCE) {
                    Scrolling { com.autrix.feature.assistant.AssistantContent(
                        driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING,
                        rootVm = vm,
                        onOpenModule = onOpenModule,
                    ) }
                } else if (module == AutrixModule.VEHICLE) {
                    Scrolling { com.autrix.feature.vehicle.VehicleContent(
                        driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING,
                        onOpenGarage = { onOpenModule(AutrixModule.GARAGE) },
                    ) }
                } else if (module == AutrixModule.GARAGE) {
                    Scrolling { com.autrix.feature.garage.GarageContent(driving = preferences.drivingMode == com.autrix.core.model.DrivingMode.DRIVING) }
                } else if (module == AutrixModule.WEATHER) {
                    Scrolling { com.autrix.feature.weather.WeatherContent() }
                } else if (module == AutrixModule.CONNECT) {
                    Scrolling { com.autrix.feature.connect.ConnectContent() }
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

@Composable
private fun Scrolling(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { content() }
}
