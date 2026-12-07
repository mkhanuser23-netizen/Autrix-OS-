package com.autrix.feature.media

import androidx.compose.ui.graphics.drawscope.scale
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixMotion
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.PanelHeader
import com.autrix.core.design.rememberPressScale
import com.autrix.media.LocalMediaPlayback
import com.autrix.media.MediaPlayback
import com.autrix.media.MediaState
import com.autrix.media.NowPlaying
import com.autrix.media.formatDuration
import kotlinx.coroutines.delay

private const val PLAY = "M8 5v14l11-7z"
private const val PAUSE = "M7 5h4v14H7zM13 5h4v14h-4z"
private const val PREV = "M6 5h2v14H6zM20 5v14L9 12z"
private const val NEXT = "M16 5h2v14h-2zM4 5v14l11-7z"

@Composable
private fun FilledIcon(path: String, tint: Color, size: Dp) {
    val parsed = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) { drawPath(parsed, tint) }
    }
}

@Composable
private fun RoundControl(path: String, label: String, primary: Boolean, size: Dp, onClick: () -> Unit) {
    val c = AutrixTheme.colors
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, 0.92f)
    Box(
        Modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .size(size)
            .clip(CircleShape)
            .then(if (primary) Modifier.shadow(14.dp, CircleShape, ambientColor = c.accent, spotColor = c.accent) else Modifier)
            .background(if (primary) Brush.verticalGradient(listOf(Color(0xFF7FE3FF), c.accent)) else SolidColor(c.panelStrong))
            .border(1.dp, if (primary) Color.Transparent else c.line, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        FilledIcon(path, if (primary) c.onAccent else c.ink, size * 0.4f)
    }
}

@Composable
private fun Controls(np: NowPlaying, media: MediaPlayback, big: Boolean) {
    val s = if (big) 64.dp else 56.dp
    Row(horizontalArrangement = Arrangement.spacedBy(if (big) 28.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundControl(PREV, "Previous track", false, s, media::previous)
        RoundControl(if (np.isPlaying) PAUSE else PLAY, if (np.isPlaying) "Pause" else "Play", true, s + 12.dp, media::playPause)
        RoundControl(NEXT, "Next track", false, s, media::next)
    }
}

@Composable
private fun rememberElapsed(playing: Boolean): Long {
    val now by produceState(SystemClock.elapsedRealtime(), playing) {
        value = SystemClock.elapsedRealtime()
        while (playing) {
            delay(500)
            value = SystemClock.elapsedRealtime()
        }
    }
    return now
}

@Composable
private fun Progress(np: NowPlaying, showTimes: Boolean) {
    val c = AutrixTheme.colors
    if (np.durationMs <= 0) return
    val pos = np.positionAt(rememberElapsed(np.isPlaying))
    val fraction = (pos.toFloat() / np.durationMs).coerceIn(0f, 1f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            val y = size.height / 2
            drawLine(c.track, Offset(0f, y), Offset(size.width, y), strokeWidth = size.height, cap = StrokeCap.Round)
            if (fraction > 0f) drawLine(c.accent, Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = size.height, cap = StrokeCap.Round)
        }
        if (showTimes) {
            Row(Modifier.fillMaxWidth()) {
                Text(formatDuration(pos), style = AutrixType.Caption, color = c.muted, modifier = Modifier.weight(1f))
                Text(formatDuration(np.durationMs), style = AutrixType.Caption, color = c.muted)
            }
        }
    }
}

@Composable
private fun Artwork(art: ImageBitmap?, size: Dp, modifier: Modifier = Modifier) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(size * 0.12f)
    Box(modifier.size(size).clip(shape).border(1.dp, c.line, shape), contentAlignment = Alignment.Center) {
        if (art != null) {
            Image(art, contentDescription = "Album art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(Brush.linearGradient(listOf(Color(0xFF0F4F80), Color(0xFF071321))), cornerRadius = CornerRadius(0f))
            }
            AutrixIcon(AutrixIcons.Media, null, c.accent, size = size * 0.4f)
        }
    }
}

private fun openNotificationAccess(context: android.content.Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun AccessExplainer(compact: Boolean, inRow: Boolean = false) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    if (inRow) {
        // Short, wide panels: message on the left, button on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Show what's playing", style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            AutrixButton("Allow", onClick = { openNotificationAccess(context) })
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Show what's playing", style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (!compact) {
            Text(
                "Android asks for notification access so AUTRIX can show the track and offer play, pause and skip. AUTRIX does not read, store or send your notifications.",
                style = AutrixType.BodySmall, color = c.muted,
            )
        }
        AutrixButton("Allow media access", onClick = { openNotificationAccess(context) })
    }
}

/** Breathing glow behind the artwork, like light from an instrument panel. Still when motion is reduced. */
@Composable
private fun AmbientHalo(modifier: Modifier) {
    val c = AutrixTheme.colors
    val reduce = com.autrix.core.design.LocalReduceMotion.current
    val breath = if (reduce) 0.7f else androidx.compose.animation.core.rememberInfiniteTransition(label = "halo").animateFloat(
        0.55f, 0.9f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3000, easing = AutrixMotion.Glide), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "breath",
    ).value
    Canvas(modifier) {
        // An ellipse that fades out exactly at the panel's inner edges, so no hard rectangle shows.
        val center = Offset(size.width / 2, size.height * 0.45f)
        val ry = size.height * 0.45f
        val rx = size.width / 2
        if (ry <= 0f || rx <= 0f) return@Canvas
        scale(scaleX = rx / ry, scaleY = 1f, pivot = center) {
            drawCircle(
                Brush.radialGradient(listOf(c.accent.copy(alpha = 0.55f * breath), com.autrix.core.design.AutrixPalette.AviationBlue.copy(alpha = 0.3f * breath), Color.Transparent), center, ry),
                ry, center,
            )
        }
    }
}

/** Album art card. Without art it shows an AUTRIX placeholder, never a made-up cover. */
@Composable
private fun ArtCard(art: ImageBitmap?, modifier: Modifier) {
    val c = AutrixTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .shadow(18.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF0F4F80), Color(0xFF071321)))),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(art, contentDescription = "Album art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.85f, size.height * 0.1f)
                listOf(0.45f to 0.5f, 0.6f to 0.12f, 0.78f to 0.07f).forEach { (k, a) ->
                    drawCircle(c.accent.copy(alpha = a), size.minDimension * k, center, style = Stroke(2.dp.toPx()))
                }
            }
            AutrixIcon(AutrixIcons.Media, null, c.accent, size = 40.dp)
        }
    }
}

@Composable
private fun TickProgress(np: NowPlaying) {
    val c = AutrixTheme.colors
    if (np.durationMs <= 0) return
    val pos = np.positionAt(rememberElapsed(np.isPlaying))
    val fraction = (pos.toFloat() / np.durationMs).coerceIn(0f, 1f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
            val n = 32
            for (i in 0..n) {
                val x = size.width * i / n
                val h = if (i % 8 == 0) 8.dp.toPx() else 4.dp.toPx()
                drawLine(c.muted.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
            }
            val y = size.height - 2.dp.toPx()
            drawLine(c.track, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
            if (fraction > 0f) {
                drawLine(
                    Brush.horizontalGradient(listOf(com.autrix.core.design.AutrixPalette.AviationBlue, c.accent), 0f, size.width * fraction),
                    Offset(0f, y), Offset(size.width * fraction, y), 4.dp.toPx(), StrokeCap.Round,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(formatDuration(pos), style = AutrixType.Caption, color = c.muted, modifier = Modifier.weight(1f))
            Text(formatDuration(np.durationMs), style = AutrixType.Caption, color = c.muted)
        }
    }
}

/** Media panel on the home cockpit (v2). [wide] lays it out as a horizontal card for portrait screens. */
@Composable
fun HomeMediaPanel(modifier: Modifier, onOpen: () -> Unit, onOpenApps: () -> Unit, wide: Boolean = false) {
    val c = AutrixTheme.colors
    val media = LocalMediaPlayback.current
    val state by media.state.collectAsStateWithLifecycle()
    GlassPanel(modifier, contentPadding = 20.dp) {
        val np = (state as? MediaState.Active)?.nowPlaying
        AmbientHalo(Modifier.fillMaxSize().alpha(if (np != null) 1f else 0.45f))
        if (np?.art != null && android.os.Build.VERSION.SDK_INT >= 31) {
            Image(np.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(56.dp).alpha(0.3f))
        }
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn(AutrixMotion.glide(AutrixMotion.STANDARD)) togetherWith fadeOut(AutrixMotion.glide(AutrixMotion.QUICK)) },
            label = "media-panel",
        ) { s ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val short = maxHeight < 300.dp
                val tiny = maxHeight < 210.dp
                val panelHeight = maxHeight
                val appsLabel = if (maxWidth < 220.dp) "Apps" else "Open apps"
                val artSide = minOf(maxHeight, 180.dp)
                when (s) {
                    is MediaState.Active -> {
                        val p = s.nowPlaying
                        val info: @Composable () -> Unit = {
                            Text(p.title, style = AutrixType.Title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(p.artist, p.appLabel).joinToString(" · "), style = AutrixType.BodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (wide) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                ArtCard(p.art, Modifier.size(artSide).clickable(role = Role.Button, onClickLabel = "Open AUTRIX Media", onClick = onOpen))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    info()
                                    TickProgress(p)
                                    Controls(p, media, big = false)
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                Column(Modifier.weight(1f).fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open AUTRIX Media", onClick = onOpen)) {
                                    if (!short) ArtCard(p.art, Modifier.fillMaxWidth().weight(1f))
                                    Spacer(Modifier.height(14.dp))
                                    info()
                                }
                                if (!tiny) {
                                    Spacer(Modifier.height(12.dp))
                                    TickProgress(p)
                                }
                                Spacer(Modifier.height(8.dp))
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Controls(p, media, big = false) }
                            }
                        }
                    }
                    MediaState.NoAccess -> Column(Modifier.fillMaxSize()) {
                        if (!tiny) PanelHeader("AUTRIX MEDIA")
                        Spacer(Modifier.weight(1f))
                        AccessExplainer(compact = short, inRow = wide && short)
                        if (tiny) Spacer(Modifier.weight(1f))
                    }
                    MediaState.NotInThisEdition -> if (wide && short) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                if (panelHeight >= 120.dp) PanelHeader("AUTRIX MEDIA")
                                Text(EDITION_TITLE, style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            AutrixButton(appsLabel, onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
                        }
                    } else Column(Modifier.fillMaxSize()) {
                        if (!tiny) PanelHeader("AUTRIX MEDIA")
                        Spacer(Modifier.weight(1f))
                        Text(EDITION_TITLE, style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (!short) Text(EDITION_REASON, style = AutrixType.BodySmall, color = c.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(12.dp))
                        AutrixButton(appsLabel, onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
                    }
                    MediaState.Idle -> if (wide && short) {
                        // Short, wide panel (small portrait screens): text left, button right.
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                if (panelHeight >= 120.dp) PanelHeader("AUTRIX MEDIA")
                                Text("Nothing playing", style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (panelHeight >= 150.dp) Text("Start music in any app.", style = AutrixType.BodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            AutrixButton(appsLabel, onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
                        }
                    } else Column(Modifier.fillMaxSize()) {
                        if (!tiny) {
                            PanelHeader("AUTRIX MEDIA")
                            Spacer(Modifier.height(14.dp))
                        }
                        if (!short && !wide) ArtCard(null, Modifier.fillMaxWidth().weight(1f)) else Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(14.dp))
                        Text("Nothing playing", style = AutrixType.Title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (!tiny) Text("Start music in any app and it appears here.", style = AutrixType.BodySmall, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(12.dp))
                        AutrixButton(appsLabel, onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
                    }
                }
            }
        }
    }
}

/** Full AUTRIX MEDIA screen. Audio only: no video is shown, in line with the driving rules. */
@Composable
fun MediaContent() {
    val c = AutrixTheme.colors
    val media = LocalMediaPlayback.current
    val state by media.state.collectAsStateWithLifecycle()
    var openFailed by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val boxHeight = maxHeight
        when (val s = state) {
            is MediaState.Active -> {
                val p = s.nowPlaying
                if (p.art != null) {
                    Image(p.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(80.dp).alpha(0.3f))
                }
                val artSize = if (wide) minOf(maxHeight * 0.85f, maxWidth * 0.4f) else minOf(maxWidth * 0.8f, maxHeight * 0.45f)
                val details: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally) {
                        Text(p.appLabel.uppercase(), style = AutrixType.Label, color = c.accent)
                        Text(p.title, style = AutrixType.Headline, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (p.artist != null) Text(p.artist, style = AutrixType.Body, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Progress(p, showTimes = true)
                        Spacer(Modifier.height(8.dp))
                        Controls(p, media, big = true)
                        Spacer(Modifier.height(8.dp))
                        AutrixButton("Open ${p.appLabel}", onClick = { openFailed = !media.openPlayingApp() }, primary = false, icon = AutrixIcons.Apps)
                        if (openFailed) Text("That app could not be opened.", style = AutrixType.Caption, color = c.warning)
                    }
                }
                if (wide) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                        Artwork(p.art, artSize)
                        details(Modifier.weight(1f).widthIn(max = 520.dp))
                    }
                } else {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Artwork(p.art, artSize)
                        details(Modifier.fillMaxWidth())
                    }
                }
            }
            MediaState.NoAccess -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 520.dp)) { AccessExplainer(compact = boxHeight < 260.dp) }
            }
            MediaState.NotInThisEdition -> Column(
                Modifier.fillMaxSize().widthIn(max = 640.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(EDITION_TITLE, style = AutrixType.Headline, color = c.ink)
                Spacer(Modifier.height(8.dp))
                Text(
                    "$EDITION_REASON Your music keeps playing in its own app, and the full edition (installed with a computer, or from an app store later) shows it here.",
                    style = AutrixType.Body, color = c.muted,
                )
            }
            MediaState.Idle -> if (boxHeight < 260.dp) {
                // Short screens: artwork beside the text instead of above it.
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Artwork(null, minOf(boxHeight, 96.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Nothing playing", style = AutrixType.Headline, color = c.ink)
                        Text("Start music, a podcast or radio in any app. Track info and controls appear here.", style = AutrixType.Body, color = c.muted)
                    }
                }
            } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Artwork(null, 120.dp)
                Spacer(Modifier.height(16.dp))
                Text("Nothing playing", style = AutrixType.Headline, color = c.ink)
                Text("Start music, a podcast or radio in any app. Track info and controls appear here.", style = AutrixType.Body, color = c.muted)
            }
        }
    }
}

private const val EDITION_TITLE = "Now playing isn't in this edition"
private const val EDITION_REASON =
    "Android blocks the notification access it needs for apps installed from the web, so this download leaves it out."
