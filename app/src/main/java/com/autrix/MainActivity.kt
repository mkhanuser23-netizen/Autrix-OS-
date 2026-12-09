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
    @Inject lateinit var weather: com.autrix.weather.WeatherRepository
    @Inject lateinit var connect: com.autrix.connect.ConnectRepository
    @Inject lateinit var vehicle: com.autrix.obd.VehicleDataRepository
    @Inject lateinit var motion: com.autrix.motion.MotionRepository
    @Inject lateinit var updates: com.autrix.update.UpdateRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CompositionLocalProvider(
                LocalMediaPlayback provides media,
                com.autrix.weather.LocalWeather provides weather,
                com.autrix.connect.LocalConnect provides connect,
                com.autrix.obd.LocalVehicle provides vehicle,
                com.autrix.motion.LocalMotion provides motion,
                com.autrix.update.LocalUpdates provides updates,
            ) { AutrixRoot() } }
    }

    override fun onPause() {
        super.onPause()
        motion.stop() // no GPS while another app is in front
    }

    override fun onResume() {
        super.onResume()
        // Picks up notification access granted in Settings and any session that started meanwhile.
        media.refresh()
        connect.start()
        weather.refreshIfStale()
        motion.start()
        updates.continueAfterPermission() // back from "Allow from this source"
        updates.check(quiet = true) // at most every few hours; shows an Update chip when one is out
    }
}
