package com.autrix.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.autrix.core.model.Backdrop
import kotlin.random.Random

private class Star(val x: Float, val y: Float, val r: Float, val a: Float)

/**
 * Cockpit wallpaper: sky gradient plus the chosen [Backdrop] (star field, aurora curtains or a
 * runway grid) and a horizon glow. Still images only, so it costs nothing per frame.
 */
@Composable
fun CockpitBackground(modifier: Modifier = Modifier, backdrop: Backdrop = Backdrop.STARFIELD) {
    val c = AutrixTheme.colors
    val stars = remember {
        val rnd = Random(7)
        List(140) { Star(rnd.nextFloat(), rnd.nextFloat() * 0.72f, 0.6f + rnd.nextFloat() * 1.1f, 0.25f + rnd.nextFloat() * 0.5f) }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
        val starScale = when (backdrop) { Backdrop.STARFIELD -> 1f; Backdrop.AURORA -> 0.55f; Backdrop.RUNWAY -> 0.4f }
        if (c.starAlpha > 0.01f) {
            stars.forEach { s ->
                if (backdrop == Backdrop.RUNWAY && s.y > 0.5f) return@forEach
                drawCircle(Color(0xFFE9F6FF), radius = s.r * density, center = Offset(s.x * size.width, s.y * size.height), alpha = s.a * c.starAlpha * starScale)
            }
        }
        when (backdrop) {
            Backdrop.STARFIELD -> Unit
            Backdrop.AURORA -> aurora(c)
            Backdrop.RUNWAY -> runway(c)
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

/** Three soft curtains of light across the upper sky, tinted with the accent colour. */
private fun DrawScope.aurora(c: AutrixColors) {
    val w = size.width
    val h = size.height
    val strength = if (c.isNight) 1f else 0.55f
    listOf(
        Triple(0.16f, 0.20f, 0.30f),
        Triple(0.30f, 0.16f, 0.20f),
        Triple(0.08f, 0.12f, 0.14f),
    ).forEachIndexed { i, (top, depth, alpha) ->
        val phase = i * 0.9f
        val path = Path().apply {
            moveTo(0f, h * (top + 0.05f * kotlin.math.sin(phase)))
            cubicTo(w * 0.3f, h * (top - 0.10f), w * 0.55f, h * (top + 0.12f), w, h * (top - 0.02f + 0.04f * kotlin.math.cos(phase)))
            lineTo(w, h * (top + depth))
            cubicTo(w * 0.6f, h * (top + depth + 0.10f), w * 0.35f, h * (top + depth - 0.08f), 0f, h * (top + depth + 0.04f))
            close()
        }
        val tint = if (i == 1) c.primaryButton else c.accent
        drawPath(
            path,
            Brush.verticalGradient(
                listOf(Color.Transparent, tint.copy(alpha = alpha * strength), Color.Transparent),
                startY = h * (top - 0.1f), endY = h * (top + depth + 0.12f),
            ),
        )
    }
}

/** A runway-style perspective grid on the lower half, fading out towards the horizon. */
private fun DrawScope.runway(c: AutrixColors) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.5f
    val vp = Offset(w / 2f, horizonY)
    val line = c.accent.copy(alpha = if (c.isNight) 0.20f else 0.16f)
    val stroke = density
    for (i in -12..12) {
        val bottomX = w / 2f + i * w * 0.11f
        drawLine(
            Brush.linearGradient(listOf(Color.Transparent, line), start = vp, end = Offset(bottomX, h)),
            vp, Offset(bottomX, h), strokeWidth = stroke,
        )
    }
    // Cross lines get closer together towards the horizon, like a real runway seen from the cockpit.
    var d = 1f
    while (d > 0.02f) {
        val y = horizonY + (h - horizonY) * d
        drawLine(line.copy(alpha = line.alpha * d), Offset(0f, y), Offset(w, y), strokeWidth = stroke)
        d *= 0.72f
    }
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = if (c.isNight) 0.28f else 0.2f), Color.Transparent)),
        Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = stroke,
    )
}
