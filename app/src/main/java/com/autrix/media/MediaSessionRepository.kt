package com.autrix.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Needed only so Android lets AUTRIX read active media sessions. It does not read or store notifications. */
class AutrixNotificationListener : NotificationListenerService()

@Singleton
class MediaSessionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : MediaPlayback {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val component = ComponentName(context, AutrixNotificationListener::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<MediaState>(MediaState.Idle)
    override val state: StateFlow<MediaState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var listening = false
    private var artCache: Pair<Bitmap, androidx.compose.ui.graphics.ImageBitmap>? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = refresh()
    }
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { attach(it.orEmpty()) }

    private fun hasAccess() = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    override fun refresh() {
        if (!com.autrix.BuildConfig.MEDIA_ACCESS) {
            _state.value = MediaState.NotInThisEdition
            return
        }
        if (manager == null || !hasAccess()) {
            attach(emptyList())
            _state.value = MediaState.NoAccess
            return
        }
        try {
            if (!listening) {
                manager.addOnActiveSessionsChangedListener(sessionsListener, component, main)
                listening = true
            }
            attach(manager.getActiveSessions(component))
        } catch (e: SecurityException) {
            listening = false
            attach(emptyList())
            _state.value = MediaState.NoAccess
        }
    }

    private fun attach(sessions: List<MediaController>) {
        val pick = pickActive(sessions) { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        if (pick?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = pick
            pick?.registerCallback(callback, main)
        }
        publish()
    }

    private fun publish() {
        val c = controller
        val md = c?.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md?.description?.title?.toString()
        if (c == null || md == null || title.isNullOrBlank()) {
            _state.value = MediaState.Idle
            return
        }
        val ps = c.playbackState
        val bitmap = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val art = bitmap?.let { b -> artCache?.takeIf { it.first === b }?.second ?: b.asImageBitmap().also { artCache = b to it } }
        _state.value = MediaState.Active(
            NowPlaying(
                title = title,
                artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                appLabel = appLabel(c.packageName),
                packageName = c.packageName,
                isPlaying = ps?.state == PlaybackState.STATE_PLAYING,
                positionMs = ps?.position ?: 0L,
                durationMs = md.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L),
                updatedAtElapsed = ps?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
                speed = ps?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
                art = art,
            ),
        )
    }

    private fun appLabel(pkg: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }

    override fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    override fun next() { controller?.transportControls?.skipToNext() }

    override fun previous() { controller?.transportControls?.skipToPrevious() }

    override fun openPlayingApp(): Boolean {
        val c = controller ?: return false
        return try {
            val activity = c.sessionActivity
            if (activity != null) {
                activity.send()
            } else {
                val launch = context.packageManager.getLaunchIntentForPackage(c.packageName) ?: return false
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
