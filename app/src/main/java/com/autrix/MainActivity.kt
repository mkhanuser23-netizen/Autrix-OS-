package com.autrix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.autrix.ui.AutrixRoot
import androidx.compose.runtime.CompositionLocalProvider
import com.autrix.media.LocalMediaPlayback
import com.autrix.media.MediaSessionRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var media: MediaSessionRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CompositionLocalProvider(LocalMediaPlayback provides media) { AutrixRoot() } }
    }

    override fun onResume() {
        super.onResume()
        // Picks up notification access granted in Settings and any session that started meanwhile.
        media.refresh()
    }
}
