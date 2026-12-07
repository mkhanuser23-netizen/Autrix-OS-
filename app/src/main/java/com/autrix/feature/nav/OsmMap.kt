package com.autrix.feature.nav

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/** Night map style: inverted OpenStreetMap tiles tinted toward AUTRIX navy and cyan. */
private val NightTiles: ColorMatrixColorFilter = run {
    val invert = ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    invert.postConcat(ColorMatrix().apply { setScale(0.45f, 0.7f, 0.95f, 1f) })
    ColorMatrixColorFilter(invert)
}

private fun configureOsmdroid(context: Context) {
    Configuration.getInstance().apply {
        // OpenStreetMap's tile policy requires an identifying user agent.
        userAgentValue = context.packageName
        osmdroidBasePath = File(context.cacheDir, "osmdroid")
        osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
    }
}

/**
 * OpenStreetMap view. Shows the user's position only when [showMyLocation] is true
 * (location permission granted). Starts on a world view: no position is invented.
 */
/** False in JVM screenshot tests, where a real map view cannot load tiles. */
val LocalLiveMap = androidx.compose.runtime.staticCompositionLocalOf { true }

@Composable
fun OsmMapIfLive(showMyLocation: Boolean, night: Boolean, modifier: Modifier) {
    // Home preview: not interactive (a tap opens AUTRIX Nav), so screen readers skip the map itself.
    if (LocalLiveMap.current) OsmMap(showMyLocation, night, recenterRequest = 0, modifier = modifier, decorative = true)
}

@Composable
fun OsmMap(showMyLocation: Boolean, night: Boolean, recenterRequest: Int, focus: Place? = null, modifier: Modifier = Modifier, decorative: Boolean = false) {
    val context = LocalContext.current
    val mapView = remember {
        configureOsmdroid(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(3.0)
            controller.setCenter(GeoPoint(20.0, 0.0))
            overlays.add(CopyrightOverlay(context).apply { setAlignRight(true) })
            if (decorative) {
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            } else {
                contentDescription = "Map. Drag to move, pinch to zoom."
            }
        }
    }
    val locationOverlay = remember { MyLocationNewOverlay(GpsMyLocationProvider(context), mapView) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            locationOverlay.disableMyLocation()
            mapView.onDetach()
        }
    }

    DisposableEffect(showMyLocation) {
        if (showMyLocation) {
            if (!mapView.overlays.contains(locationOverlay)) mapView.overlays.add(locationOverlay)
            locationOverlay.enableMyLocation()
            locationOverlay.enableFollowLocation()
            locationOverlay.runOnFirstFix {
                val fix = locationOverlay.myLocation ?: return@runOnFirstFix
                mapView.post { mapView.controller.animateTo(fix, 16.0, 900L) }
            }
        }
        onDispose { locationOverlay.disableMyLocation() }
    }

    LaunchedEffect(recenterRequest) {
        if (recenterRequest > 0 && showMyLocation) {
            locationOverlay.enableFollowLocation()
            locationOverlay.myLocation?.let { mapView.controller.animateTo(it, 16.0, 700L) }
        }
    }

    val marker = remember { Marker(mapView).apply { setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM) } }
    LaunchedEffect(focus) {
        val p = focus ?: return@LaunchedEffect
        val lat = p.lat ?: return@LaunchedEffect
        val lon = p.lon ?: return@LaunchedEffect
        val point = GeoPoint(lat, lon)
        locationOverlay.disableFollowLocation()
        marker.position = point
        marker.title = p.label
        if (!mapView.overlays.contains(marker)) mapView.overlays.add(marker)
        mapView.controller.animateTo(point, 15.0, 900L)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { it.overlayManager.tilesOverlay.setColorFilter(if (night) NightTiles else null) },
    )
}
