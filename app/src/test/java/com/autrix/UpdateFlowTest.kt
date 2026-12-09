package com.autrix

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.AutrixRoot
import com.autrix.ui.RootViewModel
import com.autrix.update.AvailableUpdate
import com.autrix.update.LocalUpdates
import com.autrix.update.UpdateSource
import com.autrix.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** An update on the release page shows an Update chip that leads to Systems, where it installs only when parked. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w1280dp-h720dp-land-mdpi")
class UpdateFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private class FakeUpdates : UpdateSource {
        override val state = MutableStateFlow<UpdateState>(UpdateState.Available(AvailableUpdate("9.9.0", "https://github.com/x", 2_097_152, null)))
        var installs = 0
        override fun check(quiet: Boolean) = Unit
        override fun downloadAndInstall() { installs++ }
        override fun openInstallPermissionSettings() = Unit
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun start(mode: DrivingMode): FakeUpdates {
        val updates = FakeUpdates()
        val vm = RootViewModel(FakePreferencesRepository().apply { state.value = UserPreferences(drivingMode = mode) })
        compose.setContent {
            CompositionLocalProvider(com.autrix.feature.nav.LocalLiveMap provides false, LocalUpdates provides updates) { AutrixRoot(vm = vm) }
        }
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        compose.onNodeWithText("Update").performClick()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        compose.onNodeWithText("AUTRIX 9.9.0 is available (2.0 MB). You have ${BuildConfig.VERSION_NAME}.").performScrollTo()
        return updates
    }

    @Test fun parkedCanInstall() {
        val updates = start(DrivingMode.PARKED)
        compose.onNodeWithText("Download and install").performScrollTo().assertIsEnabled().performClick()
        assertEquals(1, updates.installs)
    }

    /** Short head unit (1280x720 at double density): the Update chip lands on the install button, no scrolling. */
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    fun shortScreenShowsInstallRightAway() {
        val updates = FakeUpdates()
        val vm = RootViewModel(FakePreferencesRepository().apply { state.value = UserPreferences(drivingMode = DrivingMode.PARKED) })
        compose.setContent {
            CompositionLocalProvider(com.autrix.feature.nav.LocalLiveMap provides false, LocalUpdates provides updates) { AutrixRoot(vm = vm) }
        }
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Update").performClick()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        compose.onNodeWithText("Download and install").assertIsDisplayed()
        val view = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        java.io.File("build/screenshots").mkdirs()
        java.io.FileOutputStream("build/screenshots/update-available-short.png").use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        compose.onNodeWithText("Download and install").performClick()
        assertEquals(1, updates.installs)
    }

    @Test fun drivingCannotInstall() {
        start(DrivingMode.DRIVING)
        compose.onNodeWithText("Download and install").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Switch to Parked to install: AUTRIX restarts during an update.").performScrollTo()
    }
}
