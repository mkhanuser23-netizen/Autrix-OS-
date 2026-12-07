package com.autrix.feature.weather

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.PanelHeader
import com.autrix.ui.rememberTimeFormatter
import com.autrix.weather.LocalWeather
import com.autrix.weather.WeatherReport
import com.autrix.weather.WeatherState
import com.autrix.weather.degrees
import com.autrix.weather.describeWeather
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun updatedLabel(r: WeatherReport, stale: Boolean, short: Boolean = false): String {
    val t = Instant.ofEpochMilli(r.fetchedAtMillis).atZone(ZoneId.systemDefault()).toLocalTime().format(rememberTimeFormatter())
    return when {
        short -> if (stale) "LAST $t" else t
        stale -> "LAST UPDATE $t"
        else -> "UPDATED $t"
    }
}

@Composable
private fun AllowLocation() {
    val weather = LocalWeather.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { weather.refresh() }
    AutrixButton(
        "Allow location",
        onClick = { launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) },
        icon = AutrixIcons.Nav,
    )
}

/** Compact weather strip that sits under the speed dial in the v2 cockpit. */
@Composable
fun WeatherCard(modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    val state by LocalWeather.current.state.collectAsStateWithLifecycle()
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    Row(
        modifier
            .clip(shape)
            .background(c.panelStrong)
            .border(1.dp, c.line, shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Open AUTRIX Weather", onClick = onOpen)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val s = state
        Column(Modifier.weight(1f)) {
            if (s is WeatherState.Ready) {
                Text(s.report.temperatureC.degrees(), style = AutrixType.Display.copy(fontSize = 44.sp, lineHeight = 46.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = c.ink)
                Text(describeWeather(s.report.code, s.report.isDay), style = AutrixType.BodySmall, color = c.muted, maxLines = 1)
            } else {
                Text("—°", style = AutrixType.Display.copy(fontSize = 44.sp, lineHeight = 46.sp), color = c.muted)
                Text(
                    when (s) {
                        WeatherState.NoPermission -> "Tap to allow location"
                        WeatherState.Loading -> "Loading weather…"
                        is WeatherState.Unavailable -> s.reason
                        else -> ""
                    },
                    style = AutrixType.Caption, color = c.muted, maxLines = 2,
                )
            }
        }
        if (s is WeatherState.Ready) {
            val tomorrow = s.report.daily.getOrNull(1)
            Column(horizontalAlignment = Alignment.End) {
                Text(if (s.stale) updatedLabel(s.report, true, short = true) else if (tomorrow != null) "Tomorrow" else updatedLabel(s.report, false, short = true), style = AutrixType.Caption, color = if (s.stale) c.warning else c.muted)
                if (tomorrow != null) Text("${tomorrow.highC.degrees()} / ${tomorrow.lowC.degrees()}", style = AutrixType.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.ink)
            }
        }
    }
}

@Composable
fun HomeWeatherPanel(modifier: Modifier, onOpen: () -> Unit) {
    val c = AutrixTheme.colors
    val state by LocalWeather.current.state.collectAsStateWithLifecycle()
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Weather") {
        Column(Modifier.fillMaxSize()) {
            when (val s = state) {
                is WeatherState.Ready -> {
                    PanelHeader("AUTRIX WEATHER", trailing = updatedLabel(s.report, s.stale, short = true))
                    Spacer(Modifier.height(12.dp))
                    Text(s.report.temperatureC.degrees(), style = AutrixType.Display.copy(fontSize = 56.sp), color = c.ink)
                    Text(describeWeather(s.report.code, s.report.isDay), style = AutrixType.Body, color = c.muted)
                    s.report.daily.firstOrNull()?.let {
                        Text("H ${it.highC.degrees()}  L ${it.lowC.degrees()}", style = AutrixType.BodySmall, color = c.muted)
                    }
                    if (s.note != null) Text(s.note, style = AutrixType.Caption, color = c.warning)
                }
                else -> {
                    PanelHeader("AUTRIX WEATHER")
                    Spacer(Modifier.height(12.dp))
                    Text("—°", style = AutrixType.Display.copy(fontSize = 56.sp), color = c.muted)
                    Text(
                        when (s) {
                            WeatherState.NoPermission -> "Location is needed for local weather."
                            WeatherState.Loading -> "Loading weather…"
                            is WeatherState.Unavailable -> s.reason
                            else -> ""
                        },
                        style = AutrixType.BodySmall, color = c.muted,
                    )
                    if (s == WeatherState.NoPermission) {
                        Spacer(Modifier.weight(1f))
                        AllowLocation()
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherContent() {
    val c = AutrixTheme.colors
    val weather = LocalWeather.current
    val state by weather.state.collectAsStateWithLifecycle()
    Column(Modifier.widthIn(max = 760.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val s = state) {
            is WeatherState.Ready -> {
                val r = s.report
                Text(updatedLabel(r, s.stale), style = AutrixType.Label, color = if (s.stale) c.warning else c.muted)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(r.temperatureC.degrees(), style = AutrixType.Display, color = c.ink)
                    Column {
                        Text(describeWeather(r.code, r.isDay), style = AutrixType.Title, color = c.ink)
                        Text("Wind ${r.windKmh.toInt()} km/h", style = AutrixType.Body, color = c.muted)
                    }
                }
                if (s.note != null) Text(s.note, style = AutrixType.BodySmall, color = c.warning)
                if (r.daily.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        r.daily.take(5).forEach { d ->
                            GlassPanel(Modifier.weight(1f), contentPadding = 14.dp) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    val day = runCatching { LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }.getOrDefault(d.date)
                                    Text(day.uppercase(), style = AutrixType.Label, color = c.muted)
                                    Text(d.highC.degrees(), style = AutrixType.Title, color = c.ink)
                                    Text(d.lowC.degrees(), style = AutrixType.BodySmall, color = c.muted)
                                    Text(describeWeather(d.code), style = AutrixType.Caption, color = c.muted, maxLines = 2)
                                }
                            }
                        }
                    }
                }
                AutrixButton("Refresh", onClick = weather::refresh, primary = false)
            }
            WeatherState.NoPermission -> {
                Text("Local weather", style = AutrixType.Headline, color = c.ink)
                Text("AUTRIX sends an approximate location (about 1 km) to Open‑Meteo to get the forecast. Nothing else is shared.", style = AutrixType.Body, color = c.muted)
                AllowLocation()
            }
            WeatherState.Loading -> Text("Loading weather…", style = AutrixType.Body, color = c.muted)
            is WeatherState.Unavailable -> {
                Text(s.reason, style = AutrixType.Body, color = c.muted)
                AutrixButton("Try again", onClick = weather::refresh, primary = false)
            }
        }
        Text("Weather data by Open‑Meteo.com (CC BY 4.0).", style = AutrixType.Caption, color = c.muted)
    }
}
