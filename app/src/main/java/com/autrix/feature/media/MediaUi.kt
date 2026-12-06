package com.autrix.feature.media

import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
            .background(if (primary) c.accent else Color.Transparent)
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
private fun AccessExplainer(compact: Boolean) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Show what's playing", style = AutrixType.Title, color = c.ink)
        if (!compact) {
            Text(
                "Android asks for notification access so AUTRIX can show the track and offer play, pause and skip. AUTRIX does not read, store or send your notifications.",
                style = AutrixType.BodySmall, color = c.muted,
            )
        }
        AutrixButton("Allow media access", onClick = { openNotificationAccess(context) })
    }
}

/** Media panel on the home cockpit. */
@Composable
fun HomeMediaPanel(modifier: Modifier, onOpen: () -> Unit, onOpenApps: () -> Unit) {
    val c = AutrixTheme.colors
    val media = LocalMediaPlayback.current
    val state by media.state.collectAsStateWithLifecycle()
    GlassPanel(modifier, onClick = onOpen, onClickLabel = "Open AUTRIX Media") {
        val np = (state as? MediaState.Active)?.nowPlaying
        // Ambient glow from the album art, softly behind everything.
        if (np?.art != null) {
            Image(np.art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(48.dp).alpha(0.35f))
        }
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.22f), Color.Transparent), center = Offset(size.width * 0.5f, size.height * 0.3f), radius = size.width * 0.7f), radius = size.width * 0.7f, center = Offset(size.width * 0.5f, size.height * 0.3f))
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val small = maxHeight < 300.dp
            val artMax = minOf(maxWidth * 0.55f, 140.dp)
            AnimatedContent(
                targetState = state,
                contentKey = { it::class },
                transitionSpec = { fadeIn(AutrixMotion.glide(AutrixMotion.STANDARD)) togetherWith fadeOut(AutrixMotion.glide(AutrixMotion.QUICK)) },
                label = "media-panel",
            ) { s ->
                Column(Modifier.fillMaxSize()) {
                    PanelHeader("AUTRIX MEDIA", trailing = (s as? MediaState.Active)?.nowPlaying?.appLabel?.uppercase())
                    Spacer(Modifier.height(12.dp))
                    when (s) {
                        is MediaState.Active -> {
                            val p = s.nowPlaying
                            Artwork(p.art, if (small) 64.dp else artMax)
                            Spacer(Modifier.height(12.dp))
                            Text(p.title, style = AutrixType.Title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (p.artist != null) Text(p.artist, style = AutrixType.BodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            Progress(p, showTimes = false)
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Controls(p, media, big = false) }
                        }
                        MediaState.NoAccess -> {
                            Spacer(Modifier.weight(1f))
                            AccessExplainer(compact = small)
                        }
                        MediaState.Idle -> {
                            Artwork(null, 72.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("Nothing playing", style = AutrixType.Title, color = c.ink)
                            Text("Start music in any app and it appears here.", style = AutrixType.BodySmall, color = c.muted)
                            Spacer(Modifier.weight(1f))
                            AutrixButton("Open apps", onClick = onOpenApps, primary = false, icon = AutrixIcons.Apps)
                        }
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
                Box(Modifier.widthIn(max = 520.dp)) { AccessExplainer(compact = false) }
            }
            MediaState.Idle -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Artwork(null, 120.dp)
                Spacer(Modifier.height(16.dp))
                Text("Nothing playing", style = AutrixType.Headline, color = c.ink)
                Text("Start music, a podcast or radio in any app. Track info and controls appear here.", style = AutrixType.Body, color = c.muted)
            }
        }
    }
}
