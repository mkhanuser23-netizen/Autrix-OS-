package com.autrix.weather

import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DailyForecast(val date: String, val code: Int, val highC: Double, val lowC: Double)

@Serializable
data class WeatherReport(
    val temperatureC: Double,
    val code: Int,
    val isDay: Boolean,
    val windKmh: Double,
    val fetchedAtMillis: Long,
    val daily: List<DailyForecast> = emptyList(),
)

sealed interface WeatherState {
    data object NoPermission : WeatherState
    data object Loading : WeatherState
    data class Unavailable(val reason: String) : WeatherState
    /** [stale] is true when this is the last saved report because a fresh one could not be fetched. */
    data class Ready(val report: WeatherReport, val stale: Boolean, val note: String? = null) : WeatherState
}

interface WeatherSource {
    val state: StateFlow<WeatherState>
    fun refreshIfStale()
    fun refresh()
}

object NoWeather : WeatherSource {
    override val state: StateFlow<WeatherState> = MutableStateFlow(WeatherState.Unavailable("No weather service connected."))
    override fun refreshIfStale() = Unit
    override fun refresh() = Unit
}

val LocalWeather = staticCompositionLocalOf<WeatherSource> { NoWeather }

@Serializable
private class OmResponse(val current: OmCurrent, val daily: OmDaily? = null)

@Serializable
private class OmCurrent(
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("weather_code") val code: Int,
    @SerialName("is_day") val isDay: Int = 1,
    @SerialName("wind_speed_10m") val wind: Double = 0.0,
)

@Serializable
private class OmDaily(
    val time: List<String>,
    @SerialName("weather_code") val code: List<Int>,
    @SerialName("temperature_2m_max") val max: List<Double>,
    @SerialName("temperature_2m_min") val min: List<Double>,
)

internal val WeatherJson = Json { ignoreUnknownKeys = true }

/** Parses an Open-Meteo forecast response. Throws on malformed data: nothing is guessed. */
fun parseOpenMeteo(body: String, fetchedAtMillis: Long): WeatherReport {
    val r = WeatherJson.decodeFromString(OmResponse.serializer(), body)
    val d = r.daily
    val days = if (d == null) emptyList() else d.time.indices
        .filter { it < d.code.size && it < d.max.size && it < d.min.size }
        .map { DailyForecast(d.time[it], d.code[it], d.max[it], d.min[it]) }
    return WeatherReport(r.current.temperature, r.current.code, r.current.isDay == 1, r.current.wind, fetchedAtMillis, days)
}

/** Builds the request. Coordinates are rounded to about 1 km so a precise position is never sent. */
fun openMeteoUrl(lat: Double, lon: Double): String {
    fun r(v: Double) = "%.2f".format(java.util.Locale.US, v)
    return "https://api.open-meteo.com/v1/forecast?latitude=${r(lat)}&longitude=${r(lon)}" +
        "&current=temperature_2m,weather_code,is_day,wind_speed_10m" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=5&timezone=auto"
}

/** WMO weather interpretation codes, as used by Open-Meteo. */
fun describeWeather(code: Int, isDay: Boolean = true): String = when (code) {
    0 -> if (isDay) "Clear sky" else "Clear night"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Unknown conditions"
}

fun Double.degrees(): String = "${roundToInt()}°"
