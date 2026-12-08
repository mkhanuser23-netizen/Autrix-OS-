package com.autrix.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Brand palette from the AUTRIX specification. */
object AutrixPalette {
    val MidnightNavy = Color(0xFF071321)
    val DeepAviationBlue = Color(0xFF102B43)
    val AviationBlue = Color(0xFF1677B8)
    val ElectricCyan = Color(0xFF55D8FF)
    val IceWhite = Color(0xFFE9F6FF)
    val Graphite = Color(0xFF19232E)
}

/**
 * Semantic colour tokens. Every screen reads colours from here, so the visual design
 * can change (for example after mockup approval) without touching feature code.
 */
@Immutable
data class AutrixColors(
    val bgTop: Color,
    val bgBottom: Color,
    val horizon: Color,
    val starAlpha: Float,
    val panelTop: Color,
    val panelBottom: Color,
    val panelStrong: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val track: Color,
    val primaryButton: Color,
    val warning: Color,
    val positive: Color,
    val isNight: Boolean,
)

/** NIGHT FLIGHT theme. */
val NightFlight = AutrixColors(
    bgTop = Color(0xFF050E19),
    bgBottom = Color(0xFF0B2236),
    horizon = Color(0x3855D8FF),
    starAlpha = 1f,
    panelTop = Color(0x6B1E486C),
    panelBottom = Color(0x9E091829),
    panelStrong = Color(0xB8091A2C),
    line = Color(0x2496D2FF),
    ink = AutrixPalette.IceWhite,
    muted = Color(0xFF93B6CF),
    accent = AutrixPalette.ElectricCyan,
    accentSoft = Color(0x1F55D8FF),
    onAccent = AutrixPalette.MidnightNavy,
    track = Color(0x1AE9F6FF),
    primaryButton = AutrixPalette.AviationBlue,
    warning = Color(0xFFE0A43A),
    positive = Color(0xFF3FD68B),
    isNight = true,
)

/** DAY FLIGHT theme. */
val DayFlight = AutrixColors(
    bgTop = Color(0xFFF4FAFF),
    bgBottom = Color(0xFFD6EAF8),
    horizon = Color(0x291677B8),
    starAlpha = 0f,
    panelTop = Color(0xEBFFFFFF),
    panelBottom = Color(0xCCF0F8FF),
    panelStrong = Color(0xE6FFFFFF),
    line = Color(0x1A071321),
    ink = AutrixPalette.MidnightNavy,
    muted = Color(0xFF3A5A74),
    accent = AutrixPalette.AviationBlue,
    accentSoft = Color(0x1A1677B8),
    onAccent = Color.White,
    track = Color(0x1A071321),
    primaryButton = AutrixPalette.AviationBlue,
    warning = Color(0xFFA86A00),
    positive = Color(0xFF17824F),
    isNight = false,
)

/**
 * Applies the driver's accent colour. Each accent has a night and a day shade chosen for contrast on
 * that theme's background, and a button colour that keeps white text at 4.5:1 or better.
 * Warning amber stays separate so warnings and demo labels never look like decoration.
 */
fun AutrixColors.withAccent(a: com.autrix.core.model.AccentColor): AutrixColors {
    val (nightAccent, dayAccent, button) = when (a) {
        com.autrix.core.model.AccentColor.CYAN -> Triple(AutrixPalette.ElectricCyan, AutrixPalette.AviationBlue, AutrixPalette.AviationBlue)
        com.autrix.core.model.AccentColor.EMERALD -> Triple(Color(0xFF45E3A6), Color(0xFF0B7A50), Color(0xFF0B7A50))
        com.autrix.core.model.AccentColor.VIOLET -> Triple(Color(0xFFB9A2FF), Color(0xFF5B3FC4), Color(0xFF5B3FC4))
        com.autrix.core.model.AccentColor.ICE -> Triple(Color(0xFFCFE8FF), Color(0xFF34597A), Color(0xFF34597A))
    }
    val accent = if (isNight) nightAccent else dayAccent
    return copy(
        accent = accent,
        accentSoft = accent.copy(alpha = if (isNight) 0.12f else 0.10f),
        horizon = accent.copy(alpha = if (isNight) 0.22f else 0.16f),
        primaryButton = button,
    )
}
