package com.autrix.feature.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixMotion
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.InfoRow
import com.autrix.core.design.LocalReduceMotion
import com.autrix.core.design.PanelHeader
import com.autrix.core.model.AutrixModule
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.DateFormatter
import com.autrix.ui.PanelTransitionScope
import com.autrix.ui.panelKey
import com.autrix.ui.rememberNow
import com.autrix.ui.rememberTimeFormatter
import com.autrix.ui.sharedPanel
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    landscape: Boolean,
    panelScope: PanelTransitionScope?,
    onOpenModule: (AutrixModule) -> Unit,
    onOpenApps: () -> Unit,
) {
    val widgets = preferences.dashboardWidgets.ifEmpty { listOf(DashboardWidget.INSTRUMENT) }
    val reduce = LocalReduceMotion.current
    // Rotation / resize: the cockpit re-composes into the other layout with a calm crossfade.
    AnimatedContent(
        targetState = landscape,
        transitionSpec = {
            if (reduce) fadeIn(snap()) togetherWith fadeOut(snap())
            else (fadeIn(AutrixMotion.glide(AutrixMotion.EMPHASIS)) + scaleIn(AutrixMotion.glide(AutrixMotion.EMPHASIS), initialScale = 0.97f)) togetherWith
                fadeOut(AutrixMotion.glide(AutrixMotion.QUICK))
        },
        label = "orientation",
    ) { isLandscape ->
        val panel: @Composable (DashboardWidget, Modifier) -> Unit = { w, m ->
            WidgetPanel(w, preferences, m, panelScope, onOpenModule, onOpenApps)
        }
        if (isLandscape) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                widgets.forEach { w ->
                    panel(w, Modifier.weight(if (w == DashboardWidget.NAVIGATION) 1.45f else 1f).fillMaxHeight())
                }
            }
        } else {
            val first = widgets.first()
            val rest = widgets.drop(1)
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                panel(first, Modifier.fillMaxWidth().weight(1.3f))
                rest.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { w -> panel(w, Modifier.weight(1f).fillMaxHeight()) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPanel(
    widget: DashboardWidget,
    preferences: UserPreferences,
    modifier: Modifier,
    panelScope: PanelTransitionScope?,
    onOpenModule: (AutrixModule) -> Unit,
    onOpenApps: () -> Unit,
) {
    when (widget) {
        DashboardWidget.NAVIGATION -> NavigationPanel(modifier.sharedPanel(panelKey(AutrixModule.NAV.name), panelScope)) { onOpenModule(AutrixModule.NAV) }
        DashboardWidget.INSTRUMENT -> InstrumentPanel(preferences.drivingMode, modifier)
        DashboardWidget.MEDIA -> MediaPanel(modifier.sharedPanel(panelKey(AutrixModule.MEDIA.name), panelScope), onOpen = { onOpenModule(AutrixModule.MEDIA) }, onOpenApps = onOpenApps)
        DashboardWidget.WEATHER -> WeatherPanel(modifier.sharedPanel(panelKey(AutrixModule.WEATHER.name), panelScope)) { onOpenModule(AutrixModule.WEATHER) }
        DashboardWidget.VEHICLE -> VehiclePanel(preferences.drivingMode, modifier.sharedPanel(panelKey(AutrixModule.VEHICLE.name), panelScope)) { onOpenModule(AutrixModule.VEHICLE) }
    }
}

/** Navigation-display style range rings: a decorative aviation motif, not map data. */
@Composable
private fun RangeRings(modifier: Modifier) {
    val c = AutrixTheme.colors
    Canvas(modifier) {
        val center = Offset(size.width * 0.5f, size.height * 1.02f)
        val maxR = minOf(size.width * 0.8f, size.height * 0.6f)
        for (i in 1..4) drawCircle(c.line, radius = maxR * i / 4f, center = center, style = Stroke(1.2f))
        for (deg in -80..80 step 10) {
            val a = Math.toRadians(deg.toDouble() - 90.0)
            val r1 = maxR * if (deg % 30 == 0) 0.93f else 0.96f
            drawLine(c.muted.copy(alpha = 0.5f), Offset(center.x + r1 * cos(a).toFloat(), center.y + r1 * sin(a).toFloat()), Offset(center.x + maxR * cos(a).toFloat(), center.y + maxR * sin(a).toFloat()), 1.2f)
        }
    }
}

@Composable
private fun NavigationPanel(modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Nav") {
        RangeRings(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            PanelHeader("AUTRIX NAV", trailing = "OPENSTREETMAP")
            Spacer(Modifier.height(16.dp))
            Text("Where to?", style = AutrixType.Headline, color = c.ink)
            Text("Live OpenStreetMap maps arrive in Phase 3. Until then, AUTRIX hands off to your maps app.", style = AutrixType.BodySmall, color = c.muted)
            Spacer(Modifier.weight(1f))
            if (message != null) Text(message!!, style = AutrixType.Caption, color = c.warning, modifier = Modifier.padding(bottom = 8.dp))
            AutrixButton(
                text = "Open maps app",
                icon = AutrixIcons.Nav,
                onClick = {
                    message = try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        null
                    } catch (e: ActivityNotFoundException) {
                        "No maps app is installed on this head unit."
                    }
                },
            )
        }
    }
}

/** Live clock instrument: the ring sweeps the seconds of the current minute. */
@Composable
private fun InstrumentPanel(drivingMode: DrivingMode, modifier: Modifier) {
    val c = AutrixTheme.colors
    val now by rememberNow()
    val timeFormat = rememberTimeFormatter()
    GlassPanel(modifier) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            PanelHeader("INSTRUMENT", trailing = if (drivingMode == DrivingMode.DRIVING) "DRIVING" else "PARKED")
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val dial = minOf(maxWidth, maxHeight * 0.95f)
                Canvas(Modifier.size(dial)) {
                    val r = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    for (i in 0 until 60) {
                        val a = Math.toRadians(i * 6.0 - 90.0)
                        val inner = r * if (i % 5 == 0) 0.86f else 0.91f
                        drawLine(c.muted.copy(alpha = if (i % 5 == 0) 0.9f else 0.45f), Offset(center.x + inner * cos(a).toFloat(), center.y + inner * sin(a).toFloat()), Offset(center.x + r * 0.97f * cos(a).toFloat(), center.y + r * 0.97f * sin(a).toFloat()), if (i % 5 == 0) 2.5f else 1.4f, StrokeCap.Round)
                    }
                    val arcR = r * 0.78f
                    val topLeft = Offset(center.x - arcR, center.y - arcR)
                    drawArc(c.track, -90f, 360f, false, topLeft, Size(arcR * 2, arcR * 2), style = Stroke(10f, cap = StrokeCap.Round))
                    drawArc(
                        Brush.sweepGradient(listOf(c.primaryButton, c.accent, c.primaryButton), center),
                        -90f, (now.second / 60f) * 360f + 1f, false, topLeft, Size(arcR * 2, arcR * 2),
                        style = Stroke(10f, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val clockSize = (dial.value * 0.2f).coerceIn(24f, 56f)
                    Text(now.format(timeFormat), style = AutrixType.Display.copy(fontSize = clockSize.sp, lineHeight = (clockSize * 1.1f).sp), color = c.ink)
                    if (dial > 150.dp) Text(now.format(DateFormatter), style = AutrixType.BodySmall, color = c.muted)
                }
            }
        }
    }
}

@Composable
private fun MediaPanel(modifier: Modifier, onOpen: () -> Unit, onOpenApps: () -> Unit) {
    val c = AutrixTheme.colors
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Media") {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.5f, size.height * 0.3f), radius = size.width * 0.7f), radius = size.width * 0.7f, center = Offset(size.width * 0.5f, size.height * 0.3f))
        }
        Column(Modifier.fillMaxSize()) {
            PanelHeader("AUTRIX MEDIA")
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.size(88.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF0F4F80), Color(0xFF071321))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
                }
                AutrixIcon(AutrixIcons.Media, null, c.accent, size = 36.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Nothing playing", style = AutrixType.Title, color = c.ink)
            Text("Track info and controls link to the app that is playing in Phase 3.", style = AutrixType.BodySmall, color = c.muted)
            Spacer(Modifier.weight(1f))
            AutrixButton("Open apps", onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
        }
    }
}

@Composable
private fun WeatherPanel(modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Weather") {
        Column(Modifier.fillMaxSize()) {
            PanelHeader("AUTRIX WEATHER")
            Spacer(Modifier.height(12.dp))
            Text("—°", style = AutrixType.Display.copy(fontSize = 56.sp), color = c.muted)
            Text("No weather service connected yet.", style = AutrixType.BodySmall, color = c.muted)
        }
    }
}

@Composable
private fun VehiclePanel(drivingMode: DrivingMode, modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Vehicle") {
        Column(Modifier.fillMaxSize()) {
            PanelHeader("AUTRIX VEHICLE")
            Spacer(Modifier.height(8.dp))
            InfoRow("OBD-II adapter", "Not connected", valueColor = c.warning)
            InfoRow("Engine data", "No live data", valueColor = c.muted)
            InfoRow("Mode", if (drivingMode == DrivingMode.DRIVING) "Driving · simplified" else "Parked", valueColor = c.accent)
            Text("Vehicle data is read-only and never invented.", style = AutrixType.Caption.copy(fontWeight = FontWeight.Normal), color = c.muted)
        }
    }
}
