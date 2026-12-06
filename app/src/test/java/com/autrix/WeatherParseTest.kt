package com.autrix

import com.autrix.weather.describeWeather
import com.autrix.weather.openMeteoUrl
import com.autrix.weather.parseOpenMeteo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherParseTest {
    private val sample = """
        {"latitude":24.46,"longitude":54.38,"timezone":"Asia/Dubai",
         "current":{"time":"2026-12-07T03:30","temperature_2m":23.4,"weather_code":0,"is_day":0,"wind_speed_10m":9.7},
         "daily":{"time":["2026-12-07","2026-12-08"],"weather_code":[1,3],"temperature_2m_max":[28.1,27.0],"temperature_2m_min":[19.2,18.5]}}
    """.trimIndent()

    @Test fun parsesCurrentAndDaily() {
        val r = parseOpenMeteo(sample, 42L)
        assertEquals(23.4, r.temperatureC, 0.001)
        assertFalse(r.isDay)
        assertEquals(2, r.daily.size)
        assertEquals(27.0, r.daily[1].highC, 0.001)
        assertEquals(42L, r.fetchedAtMillis)
        assertEquals("Clear night", describeWeather(r.code, r.isDay))
    }

    @Test(expected = Exception::class)
    fun malformedResponseFailsInsteadOfGuessing() {
        parseOpenMeteo("""{"current":{}}""", 0L)
    }

    @Test fun urlRoundsCoordinates() {
        val u = openMeteoUrl(24.453884, 54.377344)
        assertTrue(u.contains("latitude=24.45&longitude=54.38"))
    }
}
