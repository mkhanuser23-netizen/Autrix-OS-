package com.autrix.feature.nav

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A place to navigate to. Coordinates come from the search provider or a saved destination, never guessed. */
data class Place(val label: String, val address: String, val lat: Double? = null, val lon: Double? = null)

interface PlaceSearch {
    suspend fun search(query: String): List<Place>
}

@Serializable
private class NominatimItem(val display_name: String, val lat: String, val lon: String, val name: String? = null)

private val SearchJson = Json { ignoreUnknownKeys = true }

/** Parses an OpenStreetMap Nominatim jsonv2 response; skips entries with unreadable coordinates. */
fun parseNominatim(body: String): List<Place> =
    SearchJson.decodeFromString<List<NominatimItem>>(body).mapNotNull { item ->
        val lat = item.lat.toDoubleOrNull() ?: return@mapNotNull null
        val lon = item.lon.toDoubleOrNull() ?: return@mapNotNull null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return@mapNotNull null
        val label = item.name?.takeIf { it.isNotBlank() } ?: item.display_name.substringBefore(',')
        Place(label.trim(), item.display_name, lat, lon)
    }

/**
 * OpenStreetMap search (Nominatim). Runs only when the user presses Go, never while typing,
 * in line with the Nominatim usage policy.
 */
@Singleton
class NominatimPlaceSearch @Inject constructor(@ApplicationContext private val context: Context) : PlaceSearch {
    override suspend fun search(query: String): List<Place> = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&q=" + URLEncoder.encode(query, "UTF-8")
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "AUTRIX launcher (${context.packageName})")
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            parseNominatim(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaceSearchModule {
    @Binds abstract fun bindPlaceSearch(impl: NominatimPlaceSearch): PlaceSearch
}
