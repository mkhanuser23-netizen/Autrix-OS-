package com.autrix.core.design

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * True on short screens (under 420dp of usable height, e.g. a 1280x720 head unit at double
 * density). The chrome slims down there so the panels keep enough room: smaller top bar, icon-only
 * dock, tighter module headers, and Android's status bar hidden (AUTRIX shows its own clock).
 */
val LocalShortScreen = staticCompositionLocalOf { false }
