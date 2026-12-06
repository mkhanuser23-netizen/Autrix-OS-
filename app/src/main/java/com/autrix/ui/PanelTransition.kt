package com.autrix.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.autrix.core.design.AutrixMotion
import com.autrix.core.design.LocalReduceMotion

/** Scopes needed for a home panel to grow into its full module screen (container transform). */
@OptIn(ExperimentalSharedTransitionApi::class)
class PanelTransitionScope(val shared: SharedTransitionScope, val visibility: AnimatedVisibilityScope)

@OptIn(ExperimentalSharedTransitionApi::class)
private val PanelBounds = BoundsTransform { _, _ -> tween(durationMillis = AutrixMotion.EMPHASIS, easing = AutrixMotion.Glide) }

fun panelKey(moduleName: String) = "panel-$moduleName"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedPanel(key: String, scope: PanelTransitionScope?): Modifier {
    if (scope == null || LocalReduceMotion.current) return this
    return with(scope.shared) {
        this@sharedPanel.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = scope.visibility,
            boundsTransform = PanelBounds,
        )
    }
}
