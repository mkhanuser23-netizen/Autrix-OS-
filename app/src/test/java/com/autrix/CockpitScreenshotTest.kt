package com.autrix

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

    @Test
    @Config(qualifiers = "w720dp-h1280dp-port-mdpi")
    fun portraitNight() = shot(
        "home-portrait-night",
        UserPreferences(dashboardWidgets = listOf(DashboardWidget.NAVIGATION, DashboardWidget.INSTRUMENT, DashboardWidget.MEDIA, DashboardWidget.VEHICLE)),
    )

    private fun shot(name: String, prefs: UserPreferences) {
        val repo = FakePreferencesRepository().apply { state.value = prefs }
        compose.setContent { AutrixRoot(vm = RootViewModel(repo)) }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
