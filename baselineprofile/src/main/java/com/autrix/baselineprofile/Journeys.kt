package com.autrix.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val PACKAGE = "com.autrix.launcher"

/** The everyday path: open AUTRIX, visit each main screen from the dock, come back home. Read-only. */
fun MacrobenchmarkScope.everydayJourney() {
    device.wait(Until.hasObject(By.text("Where to?")), 5_000)
    for (screen in listOf("Media", "Vehicle", "Weather", "Apps", "Systems", "Home")) {
        device.findObject(By.text(screen))?.click()
        device.waitForIdle()
    }
}
