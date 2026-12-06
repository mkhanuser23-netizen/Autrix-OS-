package com.autrix.feature.garage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.autrix.core.data.prefs.UserPreferencesRepository
import com.autrix.core.data.repo.VehicleRepository
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.PanelHeader
import com.autrix.core.model.VehicleProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GarageViewModel @Inject constructor(
    private val vehicles: VehicleRepository,
    private val prefs: UserPreferencesRepository,
) : ViewModel() {
    val all: StateFlow<List<VehicleProfile>> = vehicles.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activeId: StateFlow<Long?> = prefs.preferences.map { it.activeVehicleId }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Returns an error message, or null when saved. The first vehicle becomes active automatically. */
    fun add(name: String, make: String, model: String, year: String, onResult: (String?) -> Unit) {
        val y = year.trim()
        val parsedYear = if (y.isEmpty()) null else y.toIntOrNull() ?: return onResult("Year must be a number")
        val profile = VehicleProfile(name = name.trim(), make = make.trim(), model = model.trim(), year = parsedYear)
        viewModelScope.launch {
            vehicles.save(profile).fold(
                onSuccess = { id ->
                    if (activeId.value == null || all.value.isEmpty()) prefs.setActiveVehicle(id)
                    onResult(null)
                },
                onFailure = { onResult(it.message ?: "Could not save") },
            )
        }
    }

    fun setActive(id: Long) = viewModelScope.launch { prefs.setActiveVehicle(id) }

    fun delete(profile: VehicleProfile) = viewModelScope.launch {
        vehicles.delete(profile.id)
        if (activeId.value == profile.id) prefs.setActiveVehicle(null)
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier, number: Boolean = false) {
    val c = AutrixTheme.colors
    Box(
        modifier
            .heightIn(min = 52.dp)
            .background(c.panelStrong, RoundedCornerShape(14.dp))
            .border(1.dp, c.line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) Text(hint, style = AutrixType.Body, color = c.muted)
        BasicTextField(
            value = value,
            onValueChange = { onChange(it.take(if (number) 4 else VehicleProfile.MAX_NAME)) },
            singleLine = true,
            textStyle = AutrixType.Body.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun GarageContent(driving: Boolean, vm: GarageViewModel = hiltViewModel()) {
    val c = AutrixTheme.colors
    val vehicles by vm.all.collectAsStateWithLifecycle()
    val active by vm.activeId.collectAsStateWithLifecycle()
    Column(Modifier.widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (vehicles.isEmpty()) Text("No vehicles yet. Add your car to keep its details in one place.", style = AutrixType.Body, color = c.muted)
        vehicles.forEach { v ->
            GlassPanel(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(v.name, style = AutrixType.Title, color = c.ink)
                        val detail = listOfNotNull(v.year?.toString(), v.make.ifBlank { null }, v.model.ifBlank { null }).joinToString(" ")
                        if (detail.isNotEmpty()) Text(detail, style = AutrixType.BodySmall, color = c.muted)
                    }
                    if (v.id == active) {
                        Text("ACTIVE", style = AutrixType.Label, color = c.accent)
                    } else {
                        AutrixButton("Set active", onClick = { vm.setActive(v.id) }, primary = false)
                    }
                    if (!driving) AutrixButton("Remove", onClick = { vm.delete(v) }, primary = false)
                }
            }
        }
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PanelHeader("ADD A VEHICLE")
                if (driving) {
                    Text("Adding a vehicle is available when parked.", style = AutrixType.Body, color = c.muted)
                    return@Column
                }
                var name by rememberSaveable { mutableStateOf("") }
                var make by rememberSaveable { mutableStateOf("") }
                var model by rememberSaveable { mutableStateOf("") }
                var year by rememberSaveable { mutableStateOf("") }
                var error by rememberSaveable { mutableStateOf<String?>(null) }
                Field(name, { name = it }, "Name, e.g. My car", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(make, { make = it }, "Make", Modifier.weight(1f))
                    Field(model, { model = it }, "Model", Modifier.weight(1f))
                    Field(year, { year = it.filter(Char::isDigit) }, "Year", Modifier.weight(0.6f), number = true)
                }
                if (error != null) Text(error!!, style = AutrixType.BodySmall.copy(fontWeight = FontWeight.SemiBold), color = c.warning)
                AutrixButton("Save vehicle", onClick = {
                    vm.add(name, make, model, year) { e ->
                        error = e
                        if (e == null) { name = ""; make = ""; model = ""; year = "" }
                    }
                }, enabled = name.isNotBlank())
            }
        }
    }
}
