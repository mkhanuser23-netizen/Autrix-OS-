package com.autrix.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Draws a 24x24 stroke path from [AutrixIcons]. */
@Composable
fun AutrixIcon(path: String, contentDescription: String?, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val parsed = remember(path) { PathParser().parsePathString(path).toPath() }
    val semantic = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Canvas(modifier.size(size).then(semantic)) {
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) {
            drawPath(parsed, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Press feedback shared by every tappable element: a short, calm scale-down. */
@Composable
fun rememberPressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.97f): Float {
    val pressed by interaction.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) pressedScale else 1f, motion(AutrixMotion.QUICK), label = "press").value
}

/** Layered glass instrument panel. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.985f)
    val click = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else Modifier
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.panelTop, c.panelBottom)))
            .border(1.dp, c.line, shape)
            .drawWithContent {
                drawContent()
                // Light catching the top edge of the glass.
                val inset = 28.dp.toPx()
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = if (c.isNight) 0.16f else 0.6f), Color.Transparent), inset, size.width - inset),
                    Offset(inset, 1.dp.toPx()), Offset(size.width - inset, 1.dp.toPx()), strokeWidth = 1.dp.toPx(),
                )
            }
            .then(click)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun AutrixButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    icon: String? = null,
) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    val bg = if (primary) Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(c.primaryButton, Color.White, 0.14f), c.primaryButton)) else SolidColor(c.panelStrong)
    val fg = if (primary) Color.White else c.ink
    Row(
        modifier
            .heightIn(min = 52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(bg)
            .then(if (primary) Modifier else Modifier.border(1.dp, c.line, shape))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) AutrixIcon(icon, null, fg, size = 20.dp)
        Text(text, style = AutrixType.Body.copy(fontWeight = FontWeight.Bold), color = fg, maxLines = 1)
    }
}

@Composable
fun PanelHeader(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val c = AutrixTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = AutrixType.Label, color = c.muted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailing != null) Text(trailing, style = AutrixType.Label, color = c.accent, maxLines = 1)
    }
}

@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = AutrixTheme.colors.ink) {
    val c = AutrixTheme.colors
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = AutrixType.BodySmall, color = c.muted, modifier = Modifier.weight(1f))
        Text(value, style = AutrixType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = valueColor, textAlign = TextAlign.End)
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true) {
    val c = AutrixTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AutrixType.Body.copy(fontWeight = FontWeight.SemiBold), color = c.ink)
            if (subtitle != null) Text(subtitle, style = AutrixType.Caption, color = c.muted)
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.muted,
                uncheckedTrackColor = c.track,
                uncheckedBorderColor = c.line,
            ),
        )
    }
}

/** Segmented control whose highlight glides between options. */
@Composable
fun AutrixSegmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = AutrixTheme.colors
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(outer)
            .background(c.panelStrong)
            .border(1.dp, c.line, outer)
            .padding(4.dp),
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selectedIndex.coerceAtLeast(0), motion(AutrixMotion.STANDARD), label = "segment")
        if (selectedIndex >= 0) {
            Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(inner).background(c.accentSoft).border(1.dp, c.accent.copy(alpha = 0.5f), inner))
        }
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                val color by animateColorAsState(if (i == selectedIndex) c.accent else c.muted, motion(AutrixMotion.STANDARD), label = "segColor")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { selected = i == selectedIndex }
                        .clickable(enabled = enabled, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = AutrixType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1)
                }
            }
        }
    }
}

data class DockItem(val key: String, val label: String, val icon: String)

/** Floating dock. The highlight glides to the selected item; hidden when none matches. */
@Composable
fun AutrixDock(items: List<DockItem>, selectedIndex: Int, onSelect: (DockItem) -> Unit, modifier: Modifier = Modifier, compact: Boolean = false, iconsOnly: Boolean = false) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(28.dp)
    BoxWithConstraints(
        modifier
            .clip(shape)
            .background(c.panelStrong)
            .border(1.dp, c.line, shape)
            .padding(6.dp),
    ) {
        // Tabs never shrink below 52dp (48dp touch target + margin): in a very narrow window,
        // such as split screen, the dock scrolls sideways instead.
        val fits = maxWidth / items.size >= 52.dp
        val itemW = if (fits) maxWidth / items.size else 52.dp
        val showLabels = !iconsOnly && (!compact || itemW > 72.dp)
        Box(
            Modifier
                .then(if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                .width(itemW * items.size)
                .fillMaxHeight(),
        ) {
            val x by animateDpAsState(itemW * selectedIndex.coerceAtLeast(0), motion(AutrixMotion.EMPHASIS), label = "dock")
            val alpha by animateFloatAsState(if (selectedIndex >= 0) 1f else 0f, motion(AutrixMotion.QUICK), label = "dockAlpha")
            val hl = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .offset(x = x)
                    .width(itemW)
                    .fillMaxHeight()
                    .alpha(alpha)
                    .clip(hl)
                    .background(c.accentSoft)
                    // Soft glow rising from the bottom of the selected tab, like a lit cockpit key.
                    .drawBehind {
                        drawRect(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.30f), Color.Transparent), Offset(size.width / 2, size.height * 1.1f), size.width * 0.7f))
                        val bar = 22.dp.toPx()
                        drawLine(c.accent, Offset(size.width / 2 - bar / 2, size.height - 3.dp.toPx()), Offset(size.width / 2 + bar / 2, size.height - 3.dp.toPx()), 2.5.dp.toPx(), cap = StrokeCap.Round)
                    }
                    .border(1.dp, c.accent.copy(alpha = 0.55f), hl),
            )
            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { i, item ->
                    val selected = i == selectedIndex
                    val tint by animateColorAsState(if (selected) c.accent else c.muted, motion(AutrixMotion.STANDARD), label = "dockTint")
                    val interaction = remember { MutableInteractionSource() }
                    val scale = rememberPressScale(interaction, 0.94f)
                    Column(
                        Modifier
                            .width(itemW)
                            .fillMaxHeight()
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            // Icon-only dock (narrow screens) still tells TalkBack which tab this is.
                            .semantics { this.selected = selected; if (!showLabels) contentDescription = item.label }
                            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClickLabel = item.label) { onSelect(item) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AutrixIcon(item.icon, null, tint, size = if (compact) 20.dp else 24.dp)
                        if (showLabels) {
                            Spacer(Modifier.height(4.dp))
                            Text(item.label, style = AutrixType.Caption.copy(fontWeight = FontWeight.SemiBold), color = tint, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Small rounded status chip, optionally tappable. */
@Composable
fun StatusChip(text: String, icon: String?, color: Color, modifier: Modifier = Modifier, iconOnly: Boolean = false, onClick: (() -> Unit)? = null) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(c.panelStrong)
            .border(1.dp, c.line, shape)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .then(if (iconOnly) Modifier.widthIn(min = 48.dp).semantics { contentDescription = text } else Modifier)
            .padding(horizontal = if (iconOnly) 14.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) AutrixIcon(icon, null, color, size = 18.dp)
        if (!iconOnly) Text(text, style = AutrixType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1)
    }
}
