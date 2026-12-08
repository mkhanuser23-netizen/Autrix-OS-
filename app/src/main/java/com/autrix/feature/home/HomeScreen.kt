package com.autrix.feature.home

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.drawText
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixMotion
import com.autrix.core.design.AutrixPalette
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.LocalIntroReveal
import com.autrix.core.design.LocalReduceMotion
import com.autrix.core.design.introReveal
import com.autrix.core.model.AutrixModule
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.ObdPid
import com.autrix.core.model.Reading
import com.autrix.core.model.UserPreferences
import com.autrix.feature.media.HomeMediaPanel
import com.autrix.feature.nav.OsmMapIfLive
import com.autrix.feature.vehicle.HomeVehiclePanel
import com.autrix.feature.weather.HomeWeatherPanel
import com.autrix.feature.weather.WeatherCard
import com.autrix.motion.LocalMotion
import com.autrix.motion.compassPoint
import com.autrix.obd.LocalVehicle
import com.autrix.ui.PanelTransitionScope
import com.autrix.ui.panelKey
import com.autrix.ui.sharedPanel
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Highest speed on the dial, km/h. */
private const val DIAL_MAX = 200f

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
        if (isLandscape) LandscapeCockpit(widgets, preferences, panelScope, onOpenModule, onOpenApps)
        else PortraitCockpit(widgets, preferences, panelScope, onOpenModule, onOpenApps)
    }
}

@Composable
private fun LandscapeCockpit(
    widgets: List<DashboardWidget>,
    preferences: UserPreferences,
    panelScope: PanelTransitionScope?,
    onOpenModule: (AutrixModule) -> Unit,
    onOpenApps: () -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    // Weather sits under the speed dial when both are shown, as in the approved v2 design.
    // On short screens there is no room under the dial; on short and narrow screens weather then
    // leaves the home screen (it is one tap away in the dock) so the other panels stay readable.
    val both = DashboardWidget.INSTRUMENT in widgets && DashboardWidget.WEATHER in widgets
    val weatherUnderDial = both && maxHeight >= 300.dp
    val dropWeather = both && !weatherUnderDial && maxWidth < 900.dp
    val columns = widgets.filterNot { it == DashboardWidget.WEATHER && (weatherUnderDial || dropWeather) }
    val tight = maxWidth < 900.dp
    Row(
        Modifier.fillMaxSize().padding(horizontal = if (tight) 16.dp else 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(if (tight) 12.dp else 16.dp),
    ) {
        columns.forEach { w ->
            val m = Modifier.weight(
                when (w) {
                    DashboardWidget.NAVIGATION -> 1.45f
                    DashboardWidget.MEDIA -> 1.05f
                    DashboardWidget.INSTRUMENT -> 0.95f
                    else -> 0.9f
                },
            ).fillMaxHeight()
            Widget(w, m, preferences, panelScope, onOpenModule, onOpenApps, weatherUnderDial, wide = false)
        }
    }
  }
}

@Composable
private fun PortraitCockpit(
    widgets: List<DashboardWidget>,
    preferences: UserPreferences,
    panelScope: PanelTransitionScope?,
    onOpenModule: (AutrixModule) -> Unit,
    onOpenApps: () -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    // Short portrait screens: weather leaves the home screen (one tap away in the dock) and the
    // panels share the height more evenly so media and vehicle stay readable.
    val short = maxHeight < 560.dp
    val w: (DashboardWidget) -> Boolean = { it in widgets && !(short && it == DashboardWidget.WEATHER && DashboardWidget.INSTRUMENT in widgets) }
    val gap = if (short) 12.dp else 16.dp
    Column(
        Modifier.fillMaxSize().padding(horizontal = if (short) 16.dp else 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (w(DashboardWidget.NAVIGATION)) {
            Widget(DashboardWidget.NAVIGATION, Modifier.fillMaxWidth().weight(if (short) 1f else 1.25f), preferences, panelScope, onOpenModule, onOpenApps, false, wide = true)
        }
        if (w(DashboardWidget.INSTRUMENT) || w(DashboardWidget.WEATHER)) {
            Row(Modifier.fillMaxWidth().weight(0.8f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                if (w(DashboardWidget.INSTRUMENT)) Widget(DashboardWidget.INSTRUMENT, Modifier.weight(1f).fillMaxHeight(), preferences, panelScope, onOpenModule, onOpenApps, false, wide = true)
                if (w(DashboardWidget.WEATHER)) Widget(DashboardWidget.WEATHER, Modifier.weight(1f).fillMaxHeight(), preferences, panelScope, onOpenModule, onOpenApps, false, wide = true)
            }
        }
        if (w(DashboardWidget.MEDIA)) {
            Widget(DashboardWidget.MEDIA, Modifier.fillMaxWidth().weight(if (short) 0.75f else 0.62f), preferences, panelScope, onOpenModule, onOpenApps, false, wide = true)
        }
        if (w(DashboardWidget.VEHICLE)) {
            Widget(DashboardWidget.VEHICLE, Modifier.fillMaxWidth().weight(0.6f), preferences, panelScope, onOpenModule, onOpenApps, false, wide = true)
        }
    }
  }
}

@Composable
private fun Widget(
    w: DashboardWidget,
    modifier: Modifier,
    preferences: UserPreferences,
    panelScope: PanelTransitionScope?,
    onOpenModule: (AutrixModule) -> Unit,
    onOpenApps: () -> Unit,
    weatherUnderDial: Boolean,
    wide: Boolean,
) {
    val modifier = modifier.introReveal(1 + preferences.dashboardWidgets.indexOf(w).coerceIn(0, 2))
    when (w) {
        DashboardWidget.NAVIGATION -> NavPanel(modifier.sharedPanel(panelKey(AutrixModule.NAV.name), panelScope)) { onOpenModule(AutrixModule.NAV) }
        DashboardWidget.INSTRUMENT -> InstrumentPanel(
            modifier,
            withWeather = weatherUnderDial,
            onOpenVehicle = { onOpenModule(AutrixModule.VEHICLE) },
            onOpenWeather = { onOpenModule(AutrixModule.WEATHER) },
        )
        DashboardWidget.MEDIA -> HomeMediaPanel(modifier.sharedPanel(panelKey(AutrixModule.MEDIA.name), panelScope), onOpen = { onOpenModule(AutrixModule.MEDIA) }, onOpenApps = onOpenApps, wide = wide)
        DashboardWidget.WEATHER -> HomeWeatherPanel(modifier.sharedPanel(panelKey(AutrixModule.WEATHER.name), panelScope)) { onOpenModule(AutrixModule.WEATHER) }
        DashboardWidget.VEHICLE -> HomeVehiclePanel(preferences.drivingMode, modifier.sharedPanel(panelKey(AutrixModule.VEHICLE.name), panelScope)) { onOpenModule(AutrixModule.VEHICLE) }
    }
}

private fun Context.locationAllowed() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Live OpenStreetMap preview. The map is always north-up, so the north indicator is true by construction. */
@Composable
private fun NavPanel(modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(22.dp)
    var mapsError by remember { mutableStateOf<String?>(null) }
    BoxWithConstraints(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(if (c.isNight) listOf(Color(0xFF0A1B2D), Color(0xFF08182A)) else listOf(Color(0xFFEEF6FC), Color(0xFFE4F0F9))))
            .border(1.dp, c.line, shape),
    ) {
        MapGrid(Modifier.fillMaxSize())
        OsmMapIfLive(showMyLocation = context.locationAllowed(), night = c.isNight, modifier = Modifier.fillMaxSize())
        // The preview is not interactive: a tap anywhere opens AUTRIX NAV.
        Box(Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = "Open AUTRIX Nav", onClick = onOpen).semantics { contentDescription = "Map preview" })
        // Small panels: smaller compass (none when very narrow), title-only card, shorter button.
        val small = maxWidth < 340.dp || maxHeight < 260.dp
        val compass = when { maxWidth < 240.dp -> 0.dp; small -> 56.dp; else -> 84.dp }
        val pad = if (small) 12.dp else 16.dp
        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(pad)
                .padding(end = if (compass > 0.dp) compass + pad else 0.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.panelStrong)
                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!small) Text("AUTRIX NAV", style = AutrixType.Label, color = c.muted)
            Text("Where to?", style = AutrixType.Title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!small) Text("Search OpenStreetMap or pick a saved place", style = AutrixType.Caption, color = c.muted)
        }
        if (compass > 0.dp) NorthIndicator(Modifier.align(Alignment.TopEnd).padding(pad).size(compass), small)
        Column(Modifier.align(Alignment.BottomStart).padding(pad), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (mapsError != null) Text(mapsError!!, style = AutrixType.Caption, color = c.warning)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AutrixButton("Go", onClick = onOpen, icon = AutrixIcons.Nav)
                AutrixButton(if (small) "Maps" else "Maps app", onClick = {
                    mapsError = try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); null
                    } catch (e: ActivityNotFoundException) {
                        "No maps app installed."
                    }
                }, primary = false)
            }
        }
    }
}

/** Faint navigation grid, visible while tiles load and in JVM screenshots. */
@Composable
private fun MapGrid(modifier: Modifier) {
    val c = AutrixTheme.colors
    Canvas(modifier) {
        val step = 48.dp.toPx()
        var x = 0f
        while (x < size.width) { drawLine(c.line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f
        while (y < size.height) { drawLine(c.line, Offset(0f, y), Offset(size.width, y), 1f); y += step }
    }
}

@Composable
private fun NorthIndicator(modifier: Modifier, small: Boolean = false) {
    val c = AutrixTheme.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val center = Offset(size.width / 2, size.height / 2)
            drawCircle(c.bgTop.copy(alpha = 0.85f), r)
            drawCircle(c.line, r, style = Stroke(1.dp.toPx()))
            for (i in 0 until 36) {
                val a = Math.toRadians(i * 10.0 - 90)
                val len = if (i % 9 == 0) 8.dp.toPx() else 4.dp.toPx()
                val o = r - 3.dp.toPx()
                drawLine(
                    c.muted, Offset(center.x + (o * cos(a)).toFloat(), center.y + (o * sin(a)).toFloat()),
                    Offset(center.x + ((o - len) * cos(a)).toFloat(), center.y + ((o - len) * sin(a)).toFloat()), 1.2.dp.toPx(),
                )
            }
            val needle = Path().apply {
                moveTo(center.x, center.y - r * 0.62f)
                lineTo(center.x + r * 0.12f, center.y)
                lineTo(center.x, center.y - r * 0.12f)
                lineTo(center.x - r * 0.12f, center.y)
                close()
            }
            drawPath(needle, c.accent)
        }
        Text("N", style = AutrixType.Readout.copy(fontSize = if (small) 11.sp else 13.sp, letterSpacing = 0.sp), color = c.ink, modifier = Modifier.padding(top = if (small) 20.dp else 30.dp))
    }
}

internal data class SpeedSource(val kmh: Double?, val label: String, val demo: Boolean)

/** Speed dial: the car's own speed when OBD is live, otherwise GPS speed. Shows "—" when neither is known. */
@Composable
private fun InstrumentPanel(modifier: Modifier, withWeather: Boolean, onOpenVehicle: () -> Unit, onOpenWeather: () -> Unit) {
    val c = AutrixTheme.colors
    val motion by LocalMotion.current.state.collectAsStateWithLifecycle()
    val vehicle by LocalVehicle.current.state.collectAsStateWithLifecycle()
    val car = vehicle.snapshot.values[ObdPid.SPEED]
    val gps = motion.speedKmh
    val src = when {
        car is Reading.Live -> SpeedSource(car.value, "km/h · from car", false)
        gps is Reading.Live -> SpeedSource(gps.value, "km/h · GPS speed", false)
        car is Reading.Demo -> SpeedSource(car.value, "km/h · DEMO DATA", true)
        !motion.locationAllowed -> SpeedSource(null, "Needs location access", false)
        else -> SpeedSource(null, "Waiting for GPS", false)
    }
    val heading = (motion.headingDeg as? Reading.Live)?.value
    val reduce = LocalReduceMotion.current
    val fraction by animateFloatAsState(
        ((src.kmh ?: 0.0).toFloat() / DIAL_MAX).coerceIn(0f, 1f),
        if (reduce) snap() else AutrixMotion.glide(AutrixMotion.EMPHASIS),
        label = "speed",
    )
    GlassPanel(modifier, contentPadding = 16.dp) {
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = "Open AUTRIX Vehicle", onClick = onOpenVehicle)
                    .clearAndSetSemantics {
                        contentDescription = speedDescription(src, heading)
                        role = Role.Button
                        onClick("Open AUTRIX Vehicle") { onOpenVehicle(); true }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val dial = minOf(maxWidth, maxHeight)
                SpeedDial(fraction, Modifier.size(dial))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        src.kmh?.roundToInt()?.toString() ?: "—",
                        style = AutrixType.Display.copy(fontSize = (dial.value * 0.26f).coerceIn(36f, 88f).sp, lineHeight = (dial.value * 0.28f).coerceIn(40f, 92f).sp),
                        color = if (src.kmh == null) c.muted else c.ink,
                    )
                    Text(src.label, style = AutrixType.Caption, color = if (src.demo) c.warning else c.muted, textAlign = TextAlign.Center, maxLines = 3, modifier = Modifier.widthIn(max = dial * 0.62f))
                    if (dial > 190.dp) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            heading?.let { "HDG %03d° %s".format(it.roundToInt() % 360, compassPoint(it)) } ?: "HDG ---",
                            style = AutrixType.Readout, color = if (heading == null) c.muted else c.accent,
                        )
                    }
                }
            }
            if (withWeather) {
                Spacer(Modifier.height(12.dp))
                WeatherCard(Modifier.fillMaxWidth().height(116.dp), onOpenWeather)
            }
        }
    }
}

@Composable
private fun SpeedDial(fraction: Float, modifier: Modifier) {
    val c = AutrixTheme.colors
    val reveal = LocalIntroReveal.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = AutrixType.Caption.copy(color = c.muted)
    Canvas(modifier) {
        val r = size.minDimension / 2
        val center = Offset(size.width / 2, size.height / 2)
        drawCircle(c.line, r - 1.dp.toPx(), center, style = Stroke(1.dp.toPx()))
        // Large dials carry speed figures between the ticks and the arc, so the arc moves inward.
        val figures = r > 120.dp.toPx()
        // Ticks every 10 km/h across a 270° sweep, longer every 20. At start-up they light up one
        // after another (decoration only: the speed arc and number always show the real speed).
        val start = 135f
        val lit = reveal()
        val outer = r - 8.dp.toPx()
        for (i in 0..20) {
            val a = Math.toRadians((start + 270f * i / 20f).toDouble())
            val len = if (i % 2 == 0) 10.dp.toPx() else 5.dp.toPx()
            // A wave of light runs from 0 to the top of the scale, then every tick settles back.
            val glow = (1f - kotlin.math.abs(lit * 1.25f - i / 20f) * 6f).coerceIn(0f, 1f)
            val tick = androidx.compose.ui.graphics.lerp(c.muted, c.accent, glow)
            drawLine(
                tick, Offset(center.x + (outer * cos(a)).toFloat(), center.y + (outer * sin(a)).toFloat()),
                Offset(center.x + ((outer - len) * cos(a)).toFloat(), center.y + ((outer - len) * sin(a)).toFloat()),
                1.5.dp.toPx(), cap = StrokeCap.Round,
            )
            // Speed figures every 40 km/h on large dials.
            if (i % 4 == 0 && figures) {
                val text = measurer.measure((i * 10).toString(), labelStyle)
                val lr = outer - len - 12.dp.toPx()
                drawText(
                    text,
                    topLeft = Offset(
                        center.x + (lr * cos(a)).toFloat() - text.size.width / 2f,
                        center.y + (lr * sin(a)).toFloat() - text.size.height / 2f,
                    ),
                )
            }
        }
        val ar = if (figures) r - 58.dp.toPx() else r * 0.78f
        val topLeft = Offset(center.x - ar, center.y - ar)
        val arcSize = Size(ar * 2, ar * 2)
        val w = (r * 0.065f).coerceIn(6.dp.toPx(), 12.dp.toPx())
        drawArc(c.track, start, 270f, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        if (fraction > 0.001f) {
            val sweep = 270f * fraction
            // Glow: the same arc, wider and fainter, underneath. No blur, so it is cheap on head units.
            drawArc(c.accent.copy(alpha = 0.10f), start, sweep, false, topLeft, arcSize, style = Stroke(w * 3.2f, cap = StrokeCap.Round))
            drawArc(c.accent.copy(alpha = 0.18f), start, sweep, false, topLeft, arcSize, style = Stroke(w * 1.9f, cap = StrokeCap.Round))
            drawArc(
                Brush.linearGradient(listOf(c.primaryButton, c.accent), start = Offset(topLeft.x, topLeft.y + arcSize.height), end = Offset(topLeft.x + arcSize.width, topLeft.y)),
                start, sweep, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round),
            )
            // Glowing tip where the arc ends.
            val ta = Math.toRadians((start + sweep).toDouble())
            val tip = Offset(center.x + (ar * cos(ta)).toFloat(), center.y + (ar * sin(ta)).toFloat())
            drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.55f), Color.Transparent), tip, w * 2.4f), w * 2.4f, tip)
            drawCircle(Color.White.copy(alpha = if (c.isNight) 0.9f else 0.7f), w * 0.32f, tip)
        }
    }
}

/** One spoken sentence for TalkBack instead of separate digits and captions. */
internal fun speedDescription(src: SpeedSource, heading: Double?): String {
    val speed = src.kmh?.let { "Speed ${it.roundToInt()} kilometres per hour, ${src.label.substringAfter("· ").lowercase()}" }
        ?: "Speed unavailable, ${src.label.lowercase()}"
    val hdg = heading?.let { "Heading ${it.roundToInt() % 360} degrees ${compassPoint(it)}" } ?: "Heading unknown"
    return "$speed. $hdg."
}
