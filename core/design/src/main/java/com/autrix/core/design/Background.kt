package com.autrix.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val r: Float, val a: Float)

/** Ambient cockpit background: sky gradient, faint star field (night only) and horizon glow. Static, so it costs nothing per frame. */
@Composable
fun CockpitBackground(modifier: Modifier = Modifier) {
    val c = AutrixTheme.colors
    val stars = remember {
        val rnd = Random(7)
        List(140) { Star(rnd.nextFloat(), rnd.nextFloat() * 0.72f, 0.6f + rnd.nextFloat() * 1.1f, 0.25f + rnd.nextFloat() * 0.5f) }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
        if (c.starAlpha > 0.01f) {
            stars.forEach { s ->
                drawCircle(Color(0xFFE9F6FF), radius = s.r * density, center = Offset(s.x * size.width, s.y * size.height), alpha = s.a * c.starAlpha)
            }
        }
        drawRect(
            Brush.radialGradient(
                colors = listOf(c.horizon, Color.Transparent),
                center = Offset(size.width / 2f, size.height * 1.08f),
                radius = size.width * 0.62f,
            ),
        )
        // Horizon line, brightest in the middle like a sunrise over the instrument panel.
        val y = size.height * 0.85f
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = if (c.isNight) 0.35f else 0.25f), Color.Transparent)),
            Offset(0f, y), Offset(size.width, y), strokeWidth = density,
        )
    }
}
