package com.autrix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autrix.core.data.prefs.UserPreferencesRepository
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RootUiState(val loaded: Boolean = false, val preferences: UserPreferences = UserPreferences())

@HiltViewModel
class RootViewModel @Inject constructor(
    private val repository: UserPreferencesRepository,
) : ViewModel() {

    val state: StateFlow<RootUiState> = repository.preferences
        .map { RootUiState(loaded = true, preferences = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RootUiState())

    private val prefs get() = state.value.preferences

    fun setThemeMode(mode: ThemeMode) = launch { repository.setThemeMode(mode) }

    /** Flips between NIGHT and DAY based on what is on screen now (AUTO resolves to one of them). */
    fun toggleTheme(currentlyNight: Boolean) = setThemeMode(if (currentlyNight) ThemeMode.DAY else ThemeMode.NIGHT)

    fun setDrivingMode(mode: DrivingMode) = launch { repository.setDrivingMode(mode) }

    fun toggleDrivingMode() = setDrivingMode(if (prefs.drivingMode == DrivingMode.DRIVING) DrivingMode.PARKED else DrivingMode.DRIVING)

    fun setReduceMotion(enabled: Boolean) = launch { repository.setReduceMotion(enabled) }

    fun setAccent(accent: com.autrix.core.model.AccentColor) = launch { repository.setAccent(accent) }

    fun setBackdrop(backdrop: com.autrix.core.model.Backdrop) = launch { repository.setBackdrop(backdrop) }

    /** Layout changes are a parked-only action (spec: no complicated settings while driving). */
    fun toggleWidget(widget: DashboardWidget) {
        if (prefs.drivingMode != DrivingMode.PARKED) return
        val current = prefs.dashboardWidgets
        val next = if (widget in current) current - widget else current + widget
        launch { repository.setDashboardWidgets(next) }
    }

    /** Moves a home panel one place earlier (-1) or later (+1). Parked only. */
    fun moveWidget(widget: DashboardWidget, by: Int) {
        if (prefs.drivingMode != DrivingMode.PARKED) return
        val list = prefs.dashboardWidgets.toMutableList()
        val from = list.indexOf(widget)
        val to = from + by
        if (from < 0 || to !in list.indices) return
        list.add(to, list.removeAt(from))
        launch { repository.setDashboardWidgets(list) }
    }

    fun resetPreferences() {
        if (prefs.drivingMode != DrivingMode.PARKED) return
        launch { repository.reset() }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
