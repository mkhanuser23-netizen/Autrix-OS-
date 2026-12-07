package com.autrix

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.UserPreferences
import com.autrix.feature.nav.LocalLiveMap
import com.autrix.ui.AutrixRoot
import com.autrix.ui.RootViewModel
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Opens every module screen with its real view model and checks the two automated accessibility
 * rules: every tappable element is at least 48dp and has something for TalkBack to read.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = HiltTestApplication::class, qualifiers = "w1280dp-h720dp-land-mdpi")
class AllScreensAccessibilityTest {
    private val hilt = HiltAndroidRule(this)
    private val compose = createAndroidComposeRule<HiltTestActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(hilt).around(compose)

    @Before fun inject() = hilt.inject()

    private fun settle() {
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
    }

    private fun problems(screen: String): List<String> {
        val density = compose.activity.resources.displayMetrics.density
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        fun hasWords(n: SemanticsNode) =
            !n.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() || !n.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty()
        fun name(n: SemanticsNode) =
            n.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: "${n.boundsInRoot}"
        val small = nodes.filter { it.size.width / density < 47.5f || it.size.height / density < 47.5f }
            .map { "$screen: small target '${name(it)}' ${it.size.width / density}x${it.size.height / density}dp" }
        val unlabeled = nodes.filter { n ->
            // Like Google's SpeakableTextPresentCheck: a tap action's label is not a name.
            !hasWords(n) && n.children.none(::hasWords)
        }.map { "$screen: no label at ${it.boundsInRoot}" }
        return small + unlabeled
    }

    // A 1280x720 head unit at double density, minus Android's navigation bar.
    @Test @Config(qualifiers = "w640dp-h312dp-land-xhdpi")
    fun shortHeadUnitScreensPassAndAreSaved() {
        val repo = FakePreferencesRepository().apply { state.value = UserPreferences(drivingMode = DrivingMode.PARKED) }
        val vm = RootViewModel(repo)
        compose.setContent { CompositionLocalProvider(LocalLiveMap provides false) { AutrixRoot(vm = vm) } }
        settle()
        save("short-home")
        val found = problems("Home").toMutableList()
        for (screen in listOf("Nav", "Media", "Vehicle", "Assistant", "Weather", "Apps", "Systems")) {
            compose.onAllNodes(androidx.compose.ui.test.hasText(screen) or androidx.compose.ui.test.hasContentDescription(screen)).onFirst().performClick()
            settle()
            found += problems(screen)
            save("short-${screen.lowercase()}")
        }
        assertTrue("Accessibility problems:\n${found.joinToString("\n")}", found.isEmpty())
    }

    @Test fun everyModuleScreenPassesTouchTargetAndLabelChecks() {
        val repo = FakePreferencesRepository().apply { state.value = UserPreferences(drivingMode = DrivingMode.PARKED) }
        val vm = RootViewModel(repo)
        compose.setContent { CompositionLocalProvider(LocalLiveMap provides false) { AutrixRoot(vm = vm) } }
        settle()
        val found = mutableListOf<String>()
        for (screen in listOf("Nav", "Media", "Vehicle", "Assistant", "Weather", "Apps", "Systems")) {
            compose.onAllNodesWithText(screen).onFirst().performClick()
            settle()
            found += problems(screen)
            if (screen == "Nav" || screen == "Assistant") save("screen-${screen.lowercase()}")
        }
        assertTrue("Accessibility problems:\n${found.joinToString("\n")}", found.isEmpty())
    }

    private fun save(name: String) {
        val view = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = java.io.File("build/screenshots").apply { mkdirs() }
        java.io.FileOutputStream(java.io.File(dir, "$name.png")).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
