package com.autrix

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.AutrixRoot
import com.autrix.ui.RootViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Drives the real cockpit UI: taps, state changes and accessibility rules. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w1280dp-h720dp-land-mdpi")
class CockpitInteractionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val repo = FakePreferencesRepository()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun start(prefs: UserPreferences) {
        repo.state.value = prefs
        val vm = RootViewModel(repo)
        compose.setContent { CompositionLocalProvider(com.autrix.feature.nav.LocalLiveMap provides false) { AutrixRoot(vm = vm) } }
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
    }

    @Test fun speedDialAndHeadingSpeakOneHonestSentence() {
        start(UserPreferences())
        compose.onNodeWithContentDescription("Speed unavailable, needs location access. Heading unknown.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Heading unknown").assertIsDisplayed()
    }

    @Test fun themeChipSwitchesToDayFlight() {
        start(UserPreferences(themeMode = ThemeMode.NIGHT))
        compose.onNodeWithContentDescription("Night flight theme").performClick()
        settle()
        assertEquals(ThemeMode.DAY, repo.state.value.themeMode)
        compose.onNodeWithContentDescription("Day flight theme").assertIsDisplayed()
    }

    @Test fun drivingChipTogglesParked() {
        start(UserPreferences(drivingMode = DrivingMode.DRIVING))
        compose.onNodeWithText("Driving").performClick()
        settle()
        assertEquals(DrivingMode.PARKED, repo.state.value.drivingMode)
    }

    @Test fun dockOpensSystemsAndBackReturnsHome() {
        start(UserPreferences())
        compose.onAllNodesWithText("Systems").onFirst().performClick()
        settle()
        compose.onNodeWithText("AUTRIX SYSTEMS").assertIsDisplayed()
        compose.onAllNodesWithText("Home").onFirst().performClick()
        settle()
        compose.onNodeWithText("Where to?").assertIsDisplayed()
    }

    @Test fun homePanelsCannotBeChangedWhileDriving() {
        start(UserPreferences(drivingMode = DrivingMode.DRIVING))
        compose.onAllNodesWithText("Systems").onFirst().performClick()
        settle()
        // The home-panel toggles are shown but disabled while driving.
        compose.onAllNodes(hasText("Weather") and isToggleable() and isNotEnabled()).onFirst().assertExists()
        compose.onAllNodes(hasText("Weather") and isToggleable() and isEnabled()).assertCountEquals(0)
    }

    // Split screen / letterboxed window, as the emulator produced: tabs must stay at least 48dp.
    @Test @Config(qualifiers = "w200dp-h360dp-port-xhdpi")
    fun narrowWindowKeepsDockTabsAtLeast48dp() {
        start(UserPreferences())
        val density = compose.activity.resources.displayMetrics.density
        val tabs = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)).fetchSemanticsNodes()
        assertTrue("expected dock tabs", tabs.size >= 5)
        val small = tabs.filter { it.size.width / density < 47.5f }.map { "${it.size.width / density}dp" }
        assertTrue("Dock tabs under 48dp: $small", small.isEmpty())
    }

    @Test fun everyTappableElementIsAtLeast48dp() {
        start(UserPreferences(drivingMode = DrivingMode.PARKED, dashboardWidgets = DashboardWidget.entries))
        val clickable = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        assertTrue("expected tappable elements", clickable.size > 10)
        val density = compose.activity.resources.displayMetrics.density
        val small = clickable.filter { n ->
            val w = n.size.width / density
            val h = n.size.height / density
            w < 47.5f || h < 47.5f
        }.map { n ->
            (n.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "?") +
                " ${n.size.width / density}x${n.size.height / density}dp"
        }
        assertTrue("Touch targets under 48dp: $small", small.isEmpty())
    }

    @Test fun everyTappableElementHasALabelForTalkBack() {
        start(UserPreferences(drivingMode = DrivingMode.PARKED, dashboardWidgets = DashboardWidget.entries))
        val unlabeled = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes().filter { n ->
            val c = n.config
            c.getOrNull(SemanticsProperties.Text).isNullOrEmpty() &&
                c.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() &&
                n.children.none { ch -> !ch.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() || !ch.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() }
        }.map { "${it.boundsInRoot}" }
        assertTrue("Tappable elements without a label: $unlabeled", unlabeled.isEmpty())
    }
}
