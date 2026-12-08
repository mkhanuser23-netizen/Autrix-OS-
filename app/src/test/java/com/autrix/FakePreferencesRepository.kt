package com.autrix

import com.autrix.core.data.prefs.UserPreferencesRepository
import com.autrix.core.model.AccentColor
import com.autrix.core.model.Backdrop
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakePreferencesRepository : UserPreferencesRepository {
    val state = MutableStateFlow(UserPreferences())
    override val preferences = state
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setReduceMotion(enabled: Boolean) = state.update { it.copy(reduceMotion = enabled) }
    override suspend fun setAccent(accent: AccentColor) = state.update { it.copy(accent = accent) }
    override suspend fun setBackdrop(backdrop: Backdrop) = state.update { it.copy(backdrop = backdrop) }
    override suspend fun setDrivingMode(mode: DrivingMode) = state.update { it.copy(drivingMode = mode) }
    override suspend fun setDashboardWidgets(widgets: List<DashboardWidget>) = state.update { it.copy(dashboardWidgets = widgets) }
    override suspend fun setActiveVehicle(id: Long?) = state.update { it.copy(activeVehicleId = id) }
    override suspend fun reset() { state.value = UserPreferences() }
}

