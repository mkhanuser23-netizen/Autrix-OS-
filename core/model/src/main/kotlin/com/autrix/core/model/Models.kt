package com.autrix.core.model

/** Theme selection. AUTO follows the system day/night setting. */
enum class ThemeMode {
    NIGHT, DAY, AUTO;

    fun resolveNight(systemIsNight: Boolean): Boolean = when (this) {
        NIGHT -> true
        DAY -> false
        AUTO -> systemIsNight
    }
}

/**
 * Chosen by the driver. AUTRIX never claims to detect motion on its own, so the safe
 * default is DRIVING (simplified controls, no complex settings or text entry).
 */
enum class DrivingMode { PARKED, DRIVING }

/** Panels that can appear on the home cockpit. Order in preferences = order on screen. */
enum class DashboardWidget(val title: String) {
    NAVIGATION("Navigation"),
    INSTRUMENT("Clock and status"),
    MEDIA("Media"),
    WEATHER("Weather"),
    VEHICLE("Vehicle");

    companion object {
        val Default: List<DashboardWidget> = listOf(NAVIGATION, INSTRUMENT, WEATHER, MEDIA)
    }
}

/** The AUTRIX application ecosystem (spec section 5). */
enum class AutrixModule(
    val label: String,
    val title: String,
    val phase: Int,
    val summary: String,
    val planned: List<String>,
) {
    CORE("Home", "AUTRIX CORE", 1, "Cockpit dashboard, dock, app launcher and quick settings.", emptyList()),
    NAV(
        "Nav", "AUTRIX NAV", 3, "Navigation on OpenStreetMap maps, no account or API key needed.",
        listOf(
            "Live OpenStreetMap map with your GPS position",
            "Destination search, saved and recent places",
            "Hand-off to Google Maps or Waze for turn-by-turn",
            "Saved offline map areas",
        ),
    ),
    MEDIA(
        "Media", "AUTRIX MEDIA", 3, "Controls whatever app is playing, through Android media sessions.",
        listOf(
            "Track, artist, album and artwork from the playing app",
            "Play, pause, next, previous and progress",
            "Bluetooth audio status",
            "Artwork fallback when an app provides none",
        ),
    ),
    VEHICLE(
        "Vehicle", "AUTRIX VEHICLE", 4, "Read-only vehicle information. AUTRIX never sends commands to the car.",
        listOf(
            "Optional OBD-II adapter connection (read-only)",
            "Fuel, engine and battery readings when the car provides them",
            "Connection history and diagnostics",
            "Clearly labelled demo mode when no adapter is connected",
        ),
    ),
    INTELLIGENCE(
        "Assistant", "AUTRIX INTELLIGENCE", 5, "Hands-free assistant with short spoken answers.",
        listOf(
            "Voice input where the head unit supports it",
            "Pluggable AI provider, keys kept on a secure backend",
            "Weather and navigation help",
            "Context-aware suggestions",
        ),
    ),
    CONNECT(
        "Connect", "AUTRIX CONNECT", 3, "Bluetooth, Wi-Fi and phone connection status.",
        listOf("Bluetooth and Wi-Fi status", "Connected device information Android allows", "Pairing shortcuts", "Clear connection errors"),
    ),
    WEATHER(
        "Weather", "AUTRIX WEATHER", 3, "Current conditions and forecast from a connected weather service.",
        listOf("Current weather and forecast", "Location-based or manual location", "Offline fallback with last update time", "Never shows invented live weather"),
    ),
    GARAGE(
        "Garage", "AUTRIX GARAGE", 4, "Vehicle profiles with their own layout and settings.",
        listOf("Create and edit vehicle profiles", "Nickname and vehicle image", "Preferred dashboard layout per vehicle", "Multiple vehicles"),
    ),
    SYSTEMS("Systems", "AUTRIX SYSTEMS", 1, "Display, motion, driving mode, launcher and about.", emptyList()),
}

/** Accent colour for gauges, highlights and buttons. Warning amber and alert red stay reserved for warnings. */
enum class AccentColor(val label: String) { CYAN("Cyan"), EMERALD("Emerald"), VIOLET("Violet"), ICE("Ice") }

/** Cockpit wallpaper behind the panels. All are still images, so none costs anything per frame. */
enum class Backdrop(val label: String) { STARFIELD("Starfield"), AURORA("Aurora"), RUNWAY("Runway grid") }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.NIGHT,
    val accent: AccentColor = AccentColor.CYAN,
    val backdrop: Backdrop = Backdrop.STARFIELD,
    val reduceMotion: Boolean = false,
    val drivingMode: DrivingMode = DrivingMode.DRIVING,
    val dashboardWidgets: List<DashboardWidget> = DashboardWidget.Default,
    val activeVehicleId: Long? = null,
)

data class VehicleProfile(
    val id: Long = 0,
    val name: String,
    val make: String = "",
    val model: String = "",
    val nickname: String? = null,
    val year: Int? = null,
) {
    fun validate(): List<String> = buildList {
        if (name.isBlank()) add("Name is required")
        if (name.length > MAX_NAME) add("Name must be at most $MAX_NAME characters")
        if (year != null && year !in 1900..2100) add("Year must be between 1900 and 2100")
    }

    companion object {
        const val MAX_NAME = 40
    }
}

data class SavedDestination(
    val id: Long = 0,
    val label: String,
    val address: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isFavorite: Boolean = false,
    val lastUsedAt: Long = 0,
) {
    fun validate(): List<String> = buildList {
        if (label.isBlank()) add("Label is required")
        if ((latitude == null) != (longitude == null)) add("Latitude and longitude must be set together")
        if (latitude != null && latitude !in -90.0..90.0) add("Latitude out of range")
        if (longitude != null && longitude !in -180.0..180.0) add("Longitude out of range")
    }
}

/**
 * Every live-looking value in AUTRIX goes through this type, so the UI can never
 * present demo or missing data as real (spec: no fake live vehicle data).
 */
sealed interface Reading<out T> {
    data class Live<T>(val value: T, val timestampMillis: Long) : Reading<T>
    data class Demo<T>(val value: T) : Reading<T>
    data class Unavailable(val reason: String) : Reading<Nothing>
}
