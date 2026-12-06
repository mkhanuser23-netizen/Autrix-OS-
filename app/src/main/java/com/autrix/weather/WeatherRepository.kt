package com.autrix.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private const val STALE_AFTER_MS = 15 * 60 * 1000L

/**
 * Real weather from Open-Meteo (no API key needed). The last good report is saved and shown,
 * clearly marked, when the unit is offline. No weather is ever made up.
 */
@Singleton
class WeatherRepository @Inject constructor(@ApplicationContext private val context: Context) : WeatherSource {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheFile = File(context.filesDir, "weather_last.json")
    private val _state = MutableStateFlow<WeatherState>(WeatherState.Loading)
    override val state: StateFlow<WeatherState> = _state.asStateFlow()
    private var job: Job? = null

    private fun cached(): WeatherReport? = try {
        if (cacheFile.exists()) WeatherJson.decodeFromString(WeatherReport.serializer(), cacheFile.readText()) else null
    } catch (e: Exception) {
        null
    }

    private fun hasPermission() = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    override fun refreshIfStale() {
        val current = (_state.value as? WeatherState.Ready)
        if (current != null && !current.stale && System.currentTimeMillis() - current.report.fetchedAtMillis < STALE_AFTER_MS) return
        refresh()
    }

    override fun refresh() {
        if (job?.isActive == true) return
        job = scope.launch {
            val saved = cached()
            if (!hasPermission()) {
                _state.value = saved?.let { WeatherState.Ready(it, stale = true, note = "Allow location to update.") } ?: WeatherState.NoPermission
                return@launch
            }
            if (_state.value !is WeatherState.Ready) _state.value = saved?.let { WeatherState.Ready(it, stale = true) } ?: WeatherState.Loading
            val location = currentLocation()
            if (location == null) {
                _state.value = saved?.let { WeatherState.Ready(it, stale = true, note = "Waiting for a location fix.") }
                    ?: WeatherState.Unavailable("Waiting for a location fix.")
                return@launch
            }
            _state.value = try {
                val report = fetch(location.latitude, location.longitude)
                cacheFile.writeText(WeatherJson.encodeToString(WeatherReport.serializer(), report))
                WeatherState.Ready(report, stale = false)
            } catch (e: Exception) {
                saved?.let { WeatherState.Ready(it, stale = true, note = "Offline. Showing last update.") }
                    ?: WeatherState.Unavailable("Weather could not be loaded. Check the connection.")
            }
        }
    }

    private fun fetch(lat: Double, lon: Double): WeatherReport {
        val conn = URL(openMeteoUrl(lat, lon)).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", context.packageName)
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            return parseOpenMeteo(conn.inputStream.bufferedReader().use { it.readText() }, System.currentTimeMillis())
        } finally {
            conn.disconnect()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = lm.getProviders(true)
        val recent = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (recent != null && System.currentTimeMillis() - recent.time < 60 * 60 * 1000L) return recent
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { it in providers }
            ?: return recent
        val fresh = withTimeoutOrNull(20_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = androidx.core.os.CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(context)) { cont.resume(it) }
                } catch (e: Exception) {
                    cont.resume(null)
                }
            }
        }
        return fresh ?: recent
    }
}
