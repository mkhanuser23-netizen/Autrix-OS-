package com.autrix.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until

const val PACKAGE = "com.autrix.launcher"

/** The everyday path: open AUTRIX, visit each main screen from the dock, come back home. Read-only. */
fun MacrobenchmarkScope.everydayJourney() {
    device.wait(Until.hasObject(By.text("Where to?")), 5_000)
    Thread.sleep(3_000) // let the start-up sequence (about 1.7 s) and the panel reveal finish
    for (screen in listOf("Media", "Vehicle", "Weather", "Apps", "Systems", "Home")) openTab(screen)
}

/** Dock tabs show a text label on wide screens and a spoken name on narrow ones; the UI may redraw mid-tap. */
private fun MacrobenchmarkScope.openTab(label: String) {
    repeat(3) {
        try {
            val tab = device.wait(Until.findObject(By.text(label)), 2_000) ?: device.wait(Until.findObject(By.desc(label)), 2_000)
            tab?.click()
            device.waitForIdle()
            return
        } catch (_: StaleObjectException) {
            // Redrawn while tapping: look it up again.
        }
    }
}
