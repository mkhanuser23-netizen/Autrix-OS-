package com.autrix.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * How far the start-up reveal has got, 0 to 1. Panels glide in and gauge ticks light up as it
 * rises. It is read inside draw and layer blocks only, so it never recomposes the screen.
 * Defaults to "done", so screens shown without the intro (tests, reduced motion) are complete.
 */
val LocalIntroReveal = staticCompositionLocalOf<() -> Float> { { 1f } }

/** Panel [index] fades and glides up into place during the start-up reveal, one after another. */
fun Modifier.introReveal(index: Int): Modifier = composed {
    val reveal = LocalIntroReveal.current
    val lift = with(LocalDensity.current) { 18.dp.toPx() }
    graphicsLayer {
        val t = ((reveal() - index * 0.14f) / 0.56f).coerceIn(0f, 1f)
        val e = AutrixMotion.Glide.transform(t)
        alpha = e
        translationY = (1f - e) * lift
    }
}

/**
 * Start-up sequence, about 1.6 s, once per launch: the AUTRIX wordmark settles in as a light sweeps
 * across the horizon, then the cockpit takes over. Tap to skip. Skipped entirely with reduced motion.
 */
@Composable
fun StartupIntro(onFinished: () -> Unit) {
    val c = AutrixTheme.colors
    val p = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1300, easing = LinearEasing))
        fade.animateTo(0f, AutrixMotion.glide(AutrixMotion.STANDARD))
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Brush.verticalGradient(listOf(c.bgTop, c.bgBottom)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onFinished)
            .clearAndSetSemantics { contentDescription = "AUTRIX is starting. Tap to skip." },
        contentAlignment = Alignment.Center,
    ) {
        // Light sweep along the horizon.
        Canvas(Modifier.fillMaxSize()) {
            val t = AutrixMotion.Glide.transform((p.value / 0.8f).coerceIn(0f, 1f))
            val y = size.height * 0.62f
            val half = size.width * 0.45f * t
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, c.accent, Color.Transparent), size.width / 2 - half, size.width / 2 + half),
                Offset(size.width / 2 - half, y), Offset(size.width / 2 + half, y), strokeWidth = 2.dp.toPx(),
            )
            drawRect(
                Brush.radialGradient(listOf(c.horizon, Color.Transparent), Offset(size.width / 2, y), size.width * 0.4f * t + 1f),
                alpha = t,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "AUTRIX",
                color = c.ink,
                style = AutrixType.Display.copy(fontSize = 56.sp, fontWeight = FontWeight.Light),
                modifier = Modifier.graphicsLayer {
                    val t = AutrixMotion.Glide.transform((p.value / 0.6f).coerceIn(0f, 1f))
                    alpha = t
                    scaleX = 1.08f - 0.08f * t
                    scaleY = 1.08f - 0.08f * t
                },
                letterSpacing = 0.35.em,
            )
            Box(Modifier.fillMaxWidth().height(2.dp))
            Text(
                "AUTOMOTIVE INTELLIGENCE SYSTEM",
                color = c.accent,
                style = AutrixType.Caption,
                letterSpacing = 0.3.em,
                modifier = Modifier.graphicsLayer { alpha = AutrixMotion.Glide.transform(((p.value - 0.35f) / 0.5f).coerceIn(0f, 1f)) },
            )
        }
    }
}
