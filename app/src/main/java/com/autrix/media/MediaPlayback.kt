package com.autrix.media

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the head unit is playing, read from the playing app's media session. Never invented. */
data class NowPlaying(
    val title: String,
    val artist: String?,
    val appLabel: String,
    val packageName: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    /** elapsedRealtime when [positionMs] was reported. */
    val updatedAtElapsed: Long,
    val speed: Float,
    val art: ImageBitmap?,
) {
    /** Current position, extrapolated from the last report while playing; clamped to the track. */
    fun positionAt(nowElapsed: Long): Long {
        val p = if (isPlaying) positionMs + ((nowElapsed - updatedAtElapsed) * speed).toLong() else positionMs
        return if (durationMs > 0) p.coerceIn(0, durationMs) else p.coerceAtLeast(0)
    }
}

sealed interface MediaState {
    /** The user has not allowed AUTRIX to see media sessions. */
    data object NoAccess : MediaState
    /** This edition leaves out notification access (Android blocks it for apps installed from the web). */
    data object NotInThisEdition : MediaState
    data object Idle : MediaState
    data class Active(val nowPlaying: NowPlaying) : MediaState
}

interface MediaPlayback {
    val state: StateFlow<MediaState>
    fun refresh()
    fun playPause()
    fun next()
    fun previous()
    /** Opens the app that is playing. Returns false if it cannot be opened. */
    fun openPlayingApp(): Boolean
}

/** Prefers a session that is playing, otherwise the most recent one. */
fun <T> pickActive(sessions: List<T>, isPlaying: (T) -> Boolean): T? =
    sessions.firstOrNull(isPlaying) ?: sessions.firstOrNull()

/** Formats milliseconds as m:ss or h:mm:ss. */
fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

object NoMediaPlayback : MediaPlayback {
    override val state: StateFlow<MediaState> = MutableStateFlow(MediaState.Idle)
    override fun refresh() = Unit
    override fun playPause() = Unit
    override fun next() = Unit
    override fun previous() = Unit
    override fun openPlayingApp() = false
}

val LocalMediaPlayback = staticCompositionLocalOf<MediaPlayback> { NoMediaPlayback }
