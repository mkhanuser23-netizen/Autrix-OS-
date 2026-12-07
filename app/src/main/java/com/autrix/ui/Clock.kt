package com.autrix.ui

import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/** Device time, ticking on each minute boundary (the clock shows hours and minutes only). */
@Composable
fun rememberNow(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        value = LocalDateTime.now()
        delay(60_000L - System.currentTimeMillis() % 60_000L)
    }
}

@Composable
fun rememberTimeFormatter(): DateTimeFormatter {
    val ctx = LocalContext.current
    val is24 = DateFormat.is24HourFormat(ctx)
    return remember(is24) { DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm") }
}

val DateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM")

/** Android's "Remove animations" developer/accessibility setting. */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
            isLowEndDevice(ctx)
    }
}

/**
 * Budget head units (often 1-2 GB RAM) report themselves as low-RAM. On those, AUTRIX drops
 * looping effects (album glow, mic pulse) and uses instant transitions to keep frames smooth.
 */
fun isLowEndDevice(ctx: android.content.Context): Boolean =
    (ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice == true
