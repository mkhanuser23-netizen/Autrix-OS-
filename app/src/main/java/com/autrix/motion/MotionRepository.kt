package com.autrix.motion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import com.autrix.core.model.Reading
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Speed and heading from the unit's GPS. Unavailable until a real fix arrives; never estimated. */
data class MotionState(
    val speedKmh: Reading<Double> = Reading.Unavailable("No GPS fix"),
    val headingDeg: Reading<Double> = Reading.Unavailable("No GPS fix"),
    val gpsFix: Boolean = false,
    val locationAllowed: Boolean = false,
)

interface MotionSource {
    val state: StateFlow<MotionState>
}

object NoMotion : MotionSource {
    override val state: StateFlow<MotionState> = MutableStateFlow(MotionState())
}

val LocalMotion = staticCompositionLocalOf<MotionSource> { NoMotion }

/** GPS bearing is meaningless when nearly stopped, so heading needs at least this speed. */
const val MIN_HEADING_SPEED_KMH = 5.0

fun motionFrom(speedMps: Float?, bearing: Float?, timeMillis: Long): MotionState {
    val kmh = speedMps?.takeIf { it >= 0f }?.let { it * 3.6 }
    return MotionState(
        speedKmh = kmh?.let { Reading.Live(it, timeMillis) } ?: Reading.Unavailable("GPS does not report speed"),
        headingDeg = if (kmh != null && kmh >= MIN_HEADING_SPEED_KMH && bearing != null) Reading.Live(((bearing % 360) + 360) % 360.0, timeMillis)
        else Reading.Unavailable("Not moving"),
        gpsFix = true,
        locationAllowed = true,
    )
}

fun compassPoint(deg: Double): String = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[(((deg % 360) + 360 + 22.5) / 45).toInt() % 8]

@Singleton
class MotionRepository @Inject constructor(@ApplicationContext private val context: Context) : MotionSource {
    private val _state = MutableStateFlow(MotionState())
    override val state: StateFlow<MotionState> = _state.asStateFlow()
    private val lm = context.getSystemService(LocationManager::class.java)
    private var listening = false

    private val listener = LocationListenerCompat { loc: Location ->
        _state.value = motionFrom(if (loc.hasSpeed()) loc.speed else null, if (loc.hasBearing()) loc.bearing else null, System.currentTimeMillis())
    }

    private fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        if (listening) return
        if (lm == null || !allowed() || !lm.allProviders.contains(LocationManager.GPS_PROVIDER)) {
            _state.value = MotionState(locationAllowed = allowed())
            return
        }
        try {
            LocationManagerCompat.requestLocationUpdates(
                lm, LocationManager.GPS_PROVIDER,
                LocationRequestCompat.Builder(1_000L).setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY).build(),
                listener, Looper.getMainLooper(),
            )
            listening = true
            _state.value = _state.value.copy(locationAllowed = true)
        } catch (e: SecurityException) {
            _state.value = MotionState()
        }
    }

    @SuppressLint("MissingPermission") // removing updates is safe even if access was revoked
    fun stop() {
        if (!listening) return
        try { lm?.let { LocationManagerCompat.removeUpdates(it, listener) } } catch (_: SecurityException) {}
        listening = false
        _state.value = MotionState(locationAllowed = allowed())
    }
}
