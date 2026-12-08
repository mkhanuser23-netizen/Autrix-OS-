package com.autrix.core.design

/** Stroke icon paths on a 24x24 grid, drawn by [AutrixIcon]. No icon library needed. */
object AutrixIcons {
    const val Gps = "M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11zM12 12.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5"

    const val Wifi = "M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5h.01"
    const val Bluetooth = "M7 7l10 10-5 5V2l5 5L7 17"
    const val Offline = "M2 9a15 15 0 0 1 20 0M9 16a5 5 0 0 1 6 0M3 3l18 18"

    const val Home = "M3 11l9-7 9 7v9H3z"
    const val Nav = "M3 21l9-18 9 18-9-5z"
    const val Media = "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"
    const val Vehicle = "M3 15l2-6h14l2 6v4H3zM7 15h.01M17 15h.01"
    const val Assistant = "M12 3l2.5 6.5L21 12l-6.5 2.5L12 21l-2.5-6.5L3 12l6.5-2.5z"
    const val Connect = "M7 7l10 10-5 5V2l5 5L7 17"
    const val Weather = "M7 18h10a4 4 0 0 0 0-8 6 6 0 0 0-11.5 2A3 3 0 0 0 7 18z"
    const val Garage = "M3 10l9-6 9 6v10H3zM7 20v-6h10v6"
    const val Systems = "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2"
    const val Apps = "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"
    const val Download = "M12 3v12M7 10l5 5 5-5M4 20h16"
    const val Back = "M15 5l-7 7 7 7"
    const val Moon = "M20 14.5A8 8 0 0 1 9.5 4 8 8 0 1 0 20 14.5z"
    const val Sun = "M12 4V2M12 22v-2M4 12H2M22 12h-2M6 6L4.5 4.5M19.5 19.5L18 18M6 18l-1.5 1.5M19.5 4.5L18 6M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z"
    const val Steering = "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3.5 10h17M12 13v8M12 13a3 3 0 1 0 0-6"
    const val Parked = "M7 21V3h6a5 5 0 0 1 0 10H7"

    fun forModule(key: String): String = when (key) {
        "NAV" -> Nav
        "MEDIA" -> Media
        "VEHICLE" -> Vehicle
        "INTELLIGENCE" -> Assistant
        "CONNECT" -> Connect
        "WEATHER" -> Weather
        "GARAGE" -> Garage
        "SYSTEMS" -> Systems
        "APPS" -> Apps
        else -> Home
    }
}
