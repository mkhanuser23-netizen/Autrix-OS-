package com.autrix.core.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * AUTRIX motion tokens: calm glides with smooth deceleration and no overshoot.
 * Change motion here and the whole app follows.
 */
object AutrixMotion {
    /** Ease-out "glide": fast start, long gentle settle, never overshoots. */
    val Glide: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    const val QUICK = 220
    const val STANDARD = 380
    const val EMPHASIS = 550
    const val THEME = 700

    fun <T> glide(durationMillis: Int = STANDARD, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis, delayMillis = delayMillis, easing = Glide)

    /** Critically damped spring for gesture-driven, interruptible motion. */
    fun <T> settle(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
}

/** True when the user or Android asked for reduced motion. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Motion spec that collapses to an instant change when reduced motion is on. */
@Composable
@ReadOnlyComposable
fun <T> motion(durationMillis: Int = AutrixMotion.STANDARD): FiniteAnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else AutrixMotion.glide(durationMillis)
