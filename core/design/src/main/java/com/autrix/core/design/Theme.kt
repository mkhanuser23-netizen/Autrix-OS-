package com.autrix.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalAutrixColors = staticCompositionLocalOf { NightFlight }

object AutrixTheme {
    val colors: AutrixColors
        @Composable @ReadOnlyComposable get() = LocalAutrixColors.current
}

@Composable
private fun animate(target: Color, spec: AnimationSpec<Color>, label: String): Color =
    animateColorAsState(target, spec, label = label).value

/** Applies NIGHT FLIGHT or DAY FLIGHT, crossfading every colour when it changes. */
@Composable
fun AutrixTheme(
    night: Boolean,
    reduceMotion: Boolean = false,
    accent: com.autrix.core.model.AccentColor = com.autrix.core.model.AccentColor.CYAN,
    content: @Composable () -> Unit,
) {
    val t = (if (night) NightFlight else DayFlight).withAccent(accent)
    val spec: AnimationSpec<Color> = if (reduceMotion) snap() else AutrixMotion.glide(AutrixMotion.THEME)
    val stars = animateFloatAsState(t.starAlpha, if (reduceMotion) snap() else AutrixMotion.glide(AutrixMotion.THEME), label = "stars").value
    val colors = AutrixColors(
        bgTop = animate(t.bgTop, spec, "bgTop"),
        bgBottom = animate(t.bgBottom, spec, "bgBottom"),
        horizon = animate(t.horizon, spec, "horizon"),
        starAlpha = stars,
        panelTop = animate(t.panelTop, spec, "panelTop"),
        panelBottom = animate(t.panelBottom, spec, "panelBottom"),
        panelStrong = animate(t.panelStrong, spec, "panelStrong"),
        line = animate(t.line, spec, "line"),
        ink = animate(t.ink, spec, "ink"),
        muted = animate(t.muted, spec, "muted"),
        accent = animate(t.accent, spec, "accent"),
        accentSoft = animate(t.accentSoft, spec, "accentSoft"),
        onAccent = animate(t.onAccent, spec, "onAccent"),
        track = animate(t.track, spec, "track"),
        primaryButton = animate(t.primaryButton, spec, "primaryButton"),
        warning = animate(t.warning, spec, "warning"),
        positive = animate(t.positive, spec, "positive"),
        isNight = night,
    )
    val scheme = if (night) {
        darkColorScheme(primary = t.accent, onPrimary = t.onAccent, background = t.bgBottom, surface = t.panelStrong, onSurface = t.ink, onBackground = t.ink)
    } else {
        lightColorScheme(primary = t.accent, onPrimary = t.onAccent, background = t.bgBottom, surface = t.panelStrong, onSurface = t.ink, onBackground = t.ink)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalAutrixColors provides colors,
            LocalReduceMotion provides reduceMotion,
            content = content,
        )
    }
}
