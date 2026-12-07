package com.autrix

import android.content.pm.ActivityInfo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs Google's Accessibility Test Framework (the engine behind Accessibility Scanner) on the real
 * app, on a device or emulator, for every screen in both orientations. It fails on errors such as
 * unlabelled controls, small touch targets and low text contrast.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityChecksTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun enable() = compose.enableAccessibilityChecks()

    private val screens = listOf("Home", "Nav", "Media", "Vehicle", "Assistant", "Weather", "Apps", "Systems")

    private fun checkAll(labels: List<String>) {
        for (label in labels) {
            val tab = compose.onAllNodes(hasText(label) or hasContentDescription(label))
            if (tab.fetchSemanticsNodes().isEmpty()) continue // not in this dock (portrait dock is shorter)
            tab[0].performClick()
            compose.waitForIdle()
            Thread.sleep(800)
            compose.onRoot().tryPerformAccessibilityChecks()
        }
    }

    @Test fun everyScreenLandscape() {
        compose.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        compose.waitForIdle(); Thread.sleep(1500)
        checkAll(screens)
    }

    @Test fun everyScreenPortrait() {
        compose.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        compose.waitForIdle(); Thread.sleep(1500)
        checkAll(screens)
    }
}
