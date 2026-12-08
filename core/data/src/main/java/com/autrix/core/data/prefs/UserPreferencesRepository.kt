package com.autrix.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.autrix.core.model.AccentColor
import com.autrix.core.model.Backdrop
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReduceMotion(enabled: Boolean)
    suspend fun setAccent(accent: AccentColor)
    suspend fun setBackdrop(backdrop: Backdrop)
    suspend fun setDrivingMode(mode: DrivingMode)
    suspend fun setDashboardWidgets(widgets: List<DashboardWidget>)
    suspend fun setActiveVehicle(id: Long?)
    suspend fun reset()
}

@Singleton
class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ACCENT = stringPreferencesKey("accent")
        val BACKDROP = stringPreferencesKey("backdrop")
        val DRIVING = stringPreferencesKey("driving_mode")
        val WIDGETS = stringPreferencesKey("dashboard_widgets")
        val VEHICLE = longPreferencesKey("active_vehicle_id")
    }

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            UserPreferences(
                themeMode = p[Keys.THEME].toEnum(ThemeMode.NIGHT),
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                accent = p[Keys.ACCENT].toEnum(AccentColor.CYAN),
                backdrop = p[Keys.BACKDROP].toEnum(Backdrop.STARFIELD),
                drivingMode = p[Keys.DRIVING].toEnum(DrivingMode.DRIVING),
                dashboardWidgets = p[Keys.WIDGETS]?.let(::parseWidgets) ?: DashboardWidget.Default,
                activeVehicleId = p[Keys.VEHICLE],
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) { dataStore.edit { it[Keys.THEME] = mode.name } }
    override suspend fun setReduceMotion(enabled: Boolean) { dataStore.edit { it[Keys.REDUCE_MOTION] = enabled } }
    override suspend fun setAccent(accent: AccentColor) { dataStore.edit { it[Keys.ACCENT] = accent.name } }
    override suspend fun setBackdrop(backdrop: Backdrop) { dataStore.edit { it[Keys.BACKDROP] = backdrop.name } }
    override suspend fun setDrivingMode(mode: DrivingMode) { dataStore.edit { it[Keys.DRIVING] = mode.name } }
    override suspend fun setDashboardWidgets(widgets: List<DashboardWidget>) {
        dataStore.edit { it[Keys.WIDGETS] = widgets.distinct().joinToString(",") { w -> w.name } }
    }
    override suspend fun setActiveVehicle(id: Long?) {
        dataStore.edit { if (id == null) it.remove(Keys.VEHICLE) else it[Keys.VEHICLE] = id }
    }
    override suspend fun reset() { dataStore.edit { it.clear() } }

    private fun parseWidgets(raw: String): List<DashboardWidget> =
        if (raw.isEmpty()) emptyList()
        else raw.split(',').mapNotNull { name -> DashboardWidget.entries.firstOrNull { it.name == name } }.distinct()

    private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
        this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}
