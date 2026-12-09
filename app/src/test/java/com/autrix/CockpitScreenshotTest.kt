package com.autrix

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.autrix.core.model.DemoVehicle
import com.autrix.media.LocalMediaPlayback
import com.autrix.media.MediaPlayback
import com.autrix.media.MediaState
import com.autrix.media.NowPlaying
import com.autrix.obd.LocalVehicle
import com.autrix.obd.ObdConnection
import com.autrix.obd.PairedAdapter
import com.autrix.obd.VehicleSource
import com.autrix.obd.VehicleState
import com.autrix.weather.DailyForecast
import com.autrix.weather.LocalWeather
import com.autrix.weather.WeatherReport
import com.autrix.weather.WeatherSource
import com.autrix.weather.WeatherState
import kotlinx.coroutines.flow.MutableStateFlow
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.AutrixRoot
import com.autrix.ui.RootViewModel
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real launcher UI on the JVM and saves PNGs to app/build/screenshots,
 * so layouts can be reviewed without a head unit or emulator.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class)
class CockpitScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun landscapeNight() = shot("home-landscape-night", UserPreferences())

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun landscapeDayAllPanels() = shot(
        "home-landscape-day-5-panels",
        UserPreferences(themeMode = ThemeMode.DAY, dashboardWidgets = DashboardWidget.entries, drivingMode = DrivingMode.PARKED),
    )

    @Test
    @Config(qualifiers = "w800dp-h480dp-land-mdpi")
    fun smallLandscape() = shot("home-landscape-800x480", UserPreferences())

    // The emulated 1280x720 head unit at double density: only 640x360dp, minus Android's bars.
    @Test
    @Config(qualifiers = "w640dp-h330dp-land-xhdpi")
    fun tinyLandscape() = shot("home-landscape-640x330dp", UserPreferences())

    @Test
    @Config(qualifiers = "w360dp-h600dp-port-xhdpi")
    fun tinyPortrait() = shot("home-portrait-360x600dp", UserPreferences())

    @Test
    @Config(qualifiers = "w720dp-h1280dp-port-mdpi")
    fun portraitNight() = shot(
        "home-portrait-night",
        UserPreferences(dashboardWidgets = listOf(DashboardWidget.NAVIGATION, DashboardWidget.INSTRUMENT, DashboardWidget.MEDIA, DashboardWidget.VEHICLE)),
    )

    /** Sample sources, used only to render screenshots. The UI marks the vehicle values as demo data. */
    private object SampleMedia : MediaPlayback {
        override val state = MutableStateFlow<MediaState>(
            MediaState.Active(NowPlaying("Midnight Approach", "Sample artist", "Music", "sample", true, 98_000, 232_000, 0, 0f, null)),
        )
        override fun refresh() = Unit
        override fun playPause() = Unit
        override fun next() = Unit
        override fun previous() = Unit
        override fun openPlayingApp() = false
    }

    private object SampleWeather : WeatherSource {
        override val state = MutableStateFlow<WeatherState>(
            WeatherState.Ready(
                WeatherReport(24.0, 0, false, 9.0, System.currentTimeMillis(), listOf(DailyForecast("2026-12-07", 1, 28.0, 19.0))),
                stale = false,
            ),
        )
        override fun refreshIfStale() = Unit
        override fun refresh() = Unit
    }

    private object DemoVehicleSource : VehicleSource {
        override val state = MutableStateFlow(VehicleState(ObdConnection.Demo, DemoVehicle.snapshot(10_000)))
        override fun needsBluetoothPermission() = false
        override fun pairedAdapters() = listOf(PairedAdapter("OBDII", "00:00:00:00:00:00"))
        override fun connect(adapter: PairedAdapter) = Unit
        override fun startDemo() = Unit
        override fun stop() = Unit
        override fun readTroubleCodes() = Unit
    }

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun landscapeWithSampleSources() = shot(
        "home-landscape-sample-sources",
        UserPreferences(dashboardWidgets = listOf(DashboardWidget.NAVIGATION, DashboardWidget.MEDIA, DashboardWidget.WEATHER, DashboardWidget.VEHICLE)),
        sample = true,
    )

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun vehicleScreenDemo() = shot("vehicle-demo-parked", UserPreferences(drivingMode = DrivingMode.PARKED), sample = true, openDock = "Vehicle")

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun mediaScreen() = shot("media-playing", UserPreferences(), sample = true, openDock = "Media")

    // High-resolution renders for the promo video (docs/promo). Only when AUTRIX_AD_SHOTS=1.
    private fun adOnly() = org.junit.Assume.assumeTrue(System.getenv("AUTRIX_AD_SHOTS") == "1")

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun adHomeNight() { adOnly(); shot("ad-home-night", UserPreferences(), sample = true) }

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun adHomeDay() { adOnly(); shot("ad-home-day", UserPreferences(themeMode = ThemeMode.DAY, drivingMode = DrivingMode.PARKED, dashboardWidgets = DashboardWidget.entries), sample = true) }

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun adMedia() { adOnly(); shot("ad-media", UserPreferences(), sample = true, openDock = "Media") }

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun adVehicle() { adOnly(); shot("ad-vehicle", UserPreferences(drivingMode = DrivingMode.PARKED), sample = true, openDock = "Vehicle") }

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun adWeather() { adOnly(); shot("ad-weather", UserPreferences(), sample = true, openDock = "Weather") }

    @Test @Config(qualifiers = "w720dp-h1280dp-port-xhdpi")
    fun adPortrait() { adOnly(); shot("ad-portrait", UserPreferences(), sample = true) }

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun lookEmeraldAurora() = shot("look-emerald-aurora", UserPreferences(accent = com.autrix.core.model.AccentColor.EMERALD, backdrop = com.autrix.core.model.Backdrop.AURORA), sample = true)

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun lookVioletRunway() = shot("look-violet-runway", UserPreferences(accent = com.autrix.core.model.AccentColor.VIOLET, backdrop = com.autrix.core.model.Backdrop.RUNWAY), sample = true)

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun lookIceDayAurora() = shot("look-ice-day-aurora", UserPreferences(themeMode = ThemeMode.DAY, accent = com.autrix.core.model.AccentColor.ICE, backdrop = com.autrix.core.model.Backdrop.AURORA), sample = true)

    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun lookCyanRunwayDay() = shot("look-cyan-day-runway", UserPreferences(themeMode = ThemeMode.DAY, backdrop = com.autrix.core.model.Backdrop.RUNWAY), sample = true)

    /** Frames of the start-up sequence: the wordmark, then the panels gliding in. */
    @Test @Config(qualifiers = "w1280dp-h720dp-land-xhdpi")
    fun introFrames() {
        compose.mainClock.autoAdvance = false
        shot("intro-0700ms", UserPreferences(), sample = true, frameAt = 700)
        listOf(1000L to "intro-1700ms", 600L to "intro-2300ms").forEach { (step, name) ->
            compose.mainClock.advanceTimeBy(step); capture(name)
        }
    }

    /** All frames of the start-up sequence at 30 fps (about 4 s), for a short video. Only with AUTRIX_INTRO_FRAMES=1. */
    @Test @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    fun introVideoFrames() {
        org.junit.Assume.assumeTrue(System.getenv("AUTRIX_INTRO_FRAMES") == "1")
        compose.mainClock.autoAdvance = false
        File("build/screenshots/intro").mkdirs()
        shot("intro/frame-000", UserPreferences(), sample = true, frameAt = 0)
        for (i in 1..130) {
            compose.mainClock.advanceTimeBy(33)
            capture("intro/frame-%03d".format(i))
        }
    }

    private fun shot(name: String, prefs: UserPreferences, sample: Boolean = false, openDock: String? = null, frameAt: Long? = null) {
        val repo = FakePreferencesRepository().apply { state.value = prefs }
        val vm = RootViewModel(repo)
        compose.setContent {
            if (sample) {
                CompositionLocalProvider(
                    com.autrix.feature.nav.LocalLiveMap provides false,
                    LocalMediaPlayback provides SampleMedia,
                    LocalWeather provides SampleWeather,
                    LocalVehicle provides DemoVehicleSource,
                ) { AutrixRoot(vm = vm) }
            } else {
                CompositionLocalProvider(com.autrix.feature.nav.LocalLiveMap provides false) { AutrixRoot(vm = vm) }
            }
        }
        if (frameAt != null) { compose.mainClock.advanceTimeBy(frameAt); capture(name); return }
        // Start-up sequence (about 1.7 s) and panel reveal (about 1.1 s) finish before the picture.
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        if (openDock != null) {
            compose.onAllNodesWithText(openDock).onFirst().performClick()
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
        }
        capture(name)
    }

    private fun capture(name: String) {
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
