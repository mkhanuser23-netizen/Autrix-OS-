package com.autrix.feature.nav

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.model.SavedDestination

private const val STAR = "M12 3l2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.2l1-6.2L3 9.6l6.2-.9z"

private fun Context.hasLocationPermission() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Hands a destination to the installed maps app (Google Maps, Waze, ...). Android shows a picker if there are several. */
internal fun handOff(context: Context, place: Place): String? = try {
    val uri = if (place.lat != null && place.lon != null) {
        "geo:${place.lat},${place.lon}?q=" + Uri.encode("${place.lat},${place.lon}(${place.label})")
    } else {
        "geo:0,0?q=" + Uri.encode(place.address.ifBlank { place.label })
    }
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    null
} catch (e: ActivityNotFoundException) {
    "No maps app is installed to navigate with."
}

@Composable
fun NavContent(driving: Boolean, vm: NavViewModel = hiltViewModel()) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    var granted by rememberSaveable { mutableStateOf(context.hasLocationPermission()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var recenter by rememberSaveable { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.any { it }
        denied = !granted
    }
    val recent by vm.recent.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val search by vm.search.collectAsStateWithLifecycle()
    var focus by remember { mutableStateOf<Place?>(null) }
    val go: (Place) -> Unit = { p ->
        if (p.lat != null) focus = p
        message = handOff(context, p)
        if (message == null) vm.recordUse(p)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Side by side on wide screens and on short landscape ones, where stacking would crush the map.
        val wide = maxWidth > 760.dp || maxWidth > maxHeight * 1.6f
        val shortMap = maxHeight < 300.dp
        val map: @Composable (Modifier) -> Unit = { m ->
            Box(m.clip(RoundedCornerShape(18.dp)).border(1.dp, c.line, RoundedCornerShape(18.dp))) {
                OsmMap(showMyLocation = granted, night = c.isNight, recenterRequest = recenter, focus = focus, modifier = Modifier.fillMaxSize())
                if (granted) {
                    AutrixButton("Center on me", onClick = { recenter++ }, primary = false, icon = AutrixIcons.Nav, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
                } else {
                    PermissionCard(
                        compact = shortMap,
                        permanentlyDenied = denied && context.findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == false,
                        onAllow = { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
                        onOpenSettings = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    )
                }
            }
        }
        val side: @Composable (Modifier) -> Unit = { m ->
            Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (driving) {
                    Text("Typing a new destination is available when parked. Saved and recent places work while driving.", style = AutrixType.Caption, color = c.muted)
                } else {
                    DestinationField(onSubmit = vm::search)
                }
                SearchResults(search, onGo = { go(it); vm.clearSearch() }, onClear = vm::clearSearch)
                if (message != null) Text(message!!, style = AutrixType.Caption, color = c.warning)
                if (favorites.isNotEmpty()) {
                    Text("FAVORITES", style = AutrixType.Label, color = c.muted)
                    favorites.forEach { DestinationRow(it, onGo = go, onStar = vm::toggleFavorite) }
                }
                Text("RECENT", style = AutrixType.Label, color = c.muted)
                val recentOnly = recent.filterNot { it.isFavorite }
                if (recentOnly.isEmpty()) Text("Places you navigate to appear here.", style = AutrixType.BodySmall, color = c.muted)
                recentOnly.forEach { DestinationRow(it, onGo = go, onStar = vm::toggleFavorite) }
                Text("Map data © OpenStreetMap contributors. Turn-by-turn directions open in your maps app.", style = AutrixType.Caption, color = c.muted)
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                map(Modifier.weight(1.6f).fillMaxHeight())
                side(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                map(Modifier.weight(1.2f).fillMaxWidth())
                side(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PermissionCard(permanentlyDenied: Boolean, onAllow: () -> Unit, onOpenSettings: () -> Unit, modifier: Modifier, compact: Boolean = false) {
    val c = AutrixTheme.colors
    val note = if (permanentlyDenied) "Location is turned off for AUTRIX. You can allow it in app settings."
    else "AUTRIX uses location only to show where you are on the map. It is not stored or shared."
    if (compact) {
        // Short screens: note and button side by side so both stay fully visible.
        Row(
            modifier
                .clip(RoundedCornerShape(16.dp))
                .background(c.panelStrong)
                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(note, style = AutrixType.Caption, color = c.muted, modifier = Modifier.weight(1f))
            if (permanentlyDenied) AutrixButton("Settings", onClick = onOpenSettings, primary = false)
            else AutrixButton("Allow", onClick = onAllow)
        }
        return
    }
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.panelStrong)
            .border(1.dp, c.line, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Show your position", style = AutrixType.Body.copy(fontWeight = FontWeight.Bold), color = c.ink)
        Text(
            if (permanentlyDenied) "Location is turned off for AUTRIX. You can allow it in app settings."
            else "AUTRIX uses location only to show where you are on the map. It is not stored or shared.",
            style = AutrixType.Caption, color = c.muted,
        )
        if (permanentlyDenied) AutrixButton("Open app settings", onClick = onOpenSettings, primary = false)
        else AutrixButton("Allow location", onClick = onAllow)
    }
}

@Composable
private fun DestinationField(onSubmit: (String) -> Unit) {
    val c = AutrixTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(120) },
            singleLine = true,
            textStyle = AutrixType.Body.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (text.isNotBlank()) onSubmit(text) }),
            // The whole 52dp box is the field, so it is easy to hit and TalkBack names it.
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.panelStrong)
                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                .semantics { contentDescription = "Search destination" },
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text("Where to?", style = AutrixType.Body, color = c.muted)
                    inner()
                }
            },
        )
        AutrixButton("Go", onClick = { if (text.isNotBlank()) onSubmit(text) }, enabled = text.isNotBlank())
    }
}

@Composable
private fun DestinationRow(d: SavedDestination, onGo: (Place) -> Unit, onStar: (SavedDestination) -> Unit) {
    val c = AutrixTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.panelStrong)
            .border(1.dp, c.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClickLabel = "Navigate to ${d.label}") { onGo(d.toPlace()) }
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(d.label, style = AutrixType.Body.copy(fontWeight = FontWeight.SemiBold), color = c.ink, modifier = Modifier.weight(1f), maxLines = 1)
        Box(
            Modifier
                .size(56.dp)
                .clickable(role = Role.Checkbox, onClickLabel = if (d.isFavorite) "Remove from favorites" else "Add to favorites") { onStar(d) },
            contentAlignment = Alignment.Center,
        ) {
            AutrixIcon(STAR, null, if (d.isFavorite) c.accent else c.muted, size = 22.dp)
        }
    }
}

@Composable
private fun SearchResults(state: SearchState, onGo: (Place) -> Unit, onClear: () -> Unit) {
    val c = AutrixTheme.colors
    when (state) {
        SearchState.Idle -> Unit
        is SearchState.Searching -> Text("Searching OpenStreetMap for \u201c${state.query}\u201d…", style = AutrixType.BodySmall, color = c.muted)
        is SearchState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Search is unavailable right now. You can still send it to your maps app.", style = AutrixType.BodySmall, color = c.warning)
            PlaceRow(Place(state.query, state.query), "Send to maps app", onGo)
        }
        is SearchState.Results -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("RESULTS", style = AutrixType.Label, color = c.muted, modifier = Modifier.weight(1f))
                Text(
                    "Clear",
                    style = AutrixType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = c.accent,
                    modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClear).padding(horizontal = 12.dp, vertical = 14.dp),
                )
            }
            if (state.places.isEmpty()) Text("No places found. You can still send it to your maps app.", style = AutrixType.BodySmall, color = c.muted)
            state.places.forEach { PlaceRow(it, it.address, onGo) }
            if (state.places.isNotEmpty()) PlaceRow(Place(state.query, state.query), "Send the text to your maps app instead", onGo)
        }
    }
}

@Composable
private fun PlaceRow(place: Place, detail: String, onGo: (Place) -> Unit) {
    val c = AutrixTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.panelStrong)
            .border(1.dp, c.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClickLabel = "Navigate to ${place.label}") { onGo(place) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(place.label, style = AutrixType.Body.copy(fontWeight = FontWeight.SemiBold), color = c.ink, maxLines = 1)
        Text(detail, style = AutrixType.Caption, color = c.muted, maxLines = 2)
    }
}
