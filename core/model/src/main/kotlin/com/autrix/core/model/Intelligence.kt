package com.autrix.core.model

/** Something the user asked for that AUTRIX can do itself, on the unit, without an AI service. */
sealed interface AssistantIntent {
    data class Navigate(val destination: String) : AssistantIntent
    data class Media(val action: MediaAction) : AssistantIntent
    data object Weather : AssistantIntent
    data object Fuel : AssistantIntent
    data class Theme(val night: Boolean) : AssistantIntent
    data class Open(val module: AutrixModule) : AssistantIntent
}

enum class MediaAction { PLAY, PAUSE, NEXT, PREVIOUS }

object LocalIntentParser {
    private val navigate = Regex("^(?:please\\s+)?(?:navigate|take me|drive|directions|go|get me)(?:\\s+(?:to|towards))?\\s+(.+)$", RegexOption.IGNORE_CASE)

    fun parse(utterance: String): AssistantIntent? {
        val t = utterance.trim().trimEnd('.', '!', '?').replace(Regex("\\s+"), " ")
        if (t.isEmpty()) return null
        val l = t.lowercase()
        navigate.find(t)?.let { m ->
            val dest = m.groupValues[1].trim()
            if (dest.isNotEmpty() && dest.lowercase() !in setOf("home screen", "back")) return AssistantIntent.Navigate(dest)
        }
        return when {
            l in setOf("play", "resume", "play music", "resume music") -> AssistantIntent.Media(MediaAction.PLAY)
            l in setOf("pause", "stop", "pause music", "stop music") -> AssistantIntent.Media(MediaAction.PAUSE)
            l in setOf("next", "next song", "next track", "skip", "skip song") -> AssistantIntent.Media(MediaAction.NEXT)
            l in setOf("previous", "previous song", "previous track", "go back a song") -> AssistantIntent.Media(MediaAction.PREVIOUS)
            "weather" in l || l.startsWith("is it going to rain") || "temperature outside" in l -> AssistantIntent.Weather
            "fuel" in l || "petrol" in l || "gas left" in l -> AssistantIntent.Fuel
            l.contains("night mode") || l.contains("night flight") || l == "dark mode" -> AssistantIntent.Theme(night = true)
            l.contains("day mode") || l.contains("day flight") || l == "light mode" -> AssistantIntent.Theme(night = false)
            l.startsWith("open ") || l.startsWith("show ") -> {
                val what = l.substringAfter(' ')
                AutrixModule.entries.firstOrNull { what.contains(it.label.lowercase()) || what.contains(it.name.lowercase()) }
                    ?.let { AssistantIntent.Open(it) }
            }
            else -> null
        }
    }
}

/** What the unit honestly knows right now. Unknown values stay null; nothing is assumed. */
data class AssistantContext(
    val hour: Int,
    val driving: Boolean,
    val fuelPercent: Reading<Double>? = null,
    val coolantC: Reading<Double>? = null,
    val weatherCode: Int? = null,
    val mediaPlaying: Boolean = false,
    val mediaAvailable: Boolean = false,
    val recentDestination: String? = null,
)

data class Suggestion(val id: String, val title: String, val detail: String, val intent: AssistantIntent?, val urgent: Boolean = false)

/** Small, explainable rules. A Demo reading never triggers a warning about the real car. */
object SuggestionEngine {
    private fun Reading<Double>?.live(): Double? = (this as? Reading.Live)?.value

    fun suggest(ctx: AssistantContext): List<Suggestion> = buildList {
        ctx.coolantC.live()?.takeIf { it >= 110 }?.let {
            add(Suggestion("hot", "Engine running hot", "Coolant is ${it.toInt()}°C. Stop somewhere safe and let it cool.", null, urgent = true))
        }
        ctx.fuelPercent.live()?.takeIf { it < 15 }?.let {
            add(Suggestion("fuel", "Fuel is low", "About ${it.toInt()}% left. Find a fuel station?", AssistantIntent.Navigate("fuel station"), urgent = true))
        }
        if (ctx.weatherCode != null && ctx.weatherCode in RAIN_OR_FOG) {
            add(Suggestion("weather", "Take care on the road", "Rain or fog is reported nearby.", AssistantIntent.Weather))
        }
        if (ctx.recentDestination != null && ctx.hour in 6..10) {
            add(Suggestion("commute", "Heading to ${ctx.recentDestination}?", "Your most recent destination.", AssistantIntent.Navigate(ctx.recentDestination)))
        }
        if (ctx.mediaAvailable && !ctx.mediaPlaying && ctx.driving) {
            add(Suggestion("music", "Resume your audio", "Pick up where you left off.", AssistantIntent.Media(MediaAction.PLAY)))
        }
        if (ctx.hour >= 20 || ctx.hour < 6) {
            add(Suggestion("night", "Night flight", "Switch to the darker cockpit.", AssistantIntent.Theme(night = true)))
        }
    }.sortedByDescending { it.urgent }

    private val RAIN_OR_FOG = setOf(45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
}

/** Keeps spoken replies short while driving: at most two sentences and [maxWords] words. */
fun shortenForSpeech(text: String, maxWords: Int = 35): String {
    val clean = text.replace(Regex("[*_#`>]+"), "").replace(Regex("\\s+"), " ").trim()
    val sentences = Regex("(?<=[.!?])\\s+").split(clean).filter { it.isNotBlank() }.take(2).joinToString(" ")
    val words = sentences.split(' ')
    return if (words.size <= maxWords) sentences else words.take(maxWords).joinToString(" ").trimEnd(',', ';', ':') + "…"
}
