package com.autrix.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.autrix.core.data.prefs.DataStoreUserPreferencesRepository
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserPreferencesRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun dataStore(scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(tmp.root, "test.preferences_pb") })

    @Test
    fun emptyStoreGivesSafeDefaults() = runTest {
        val repo = DataStoreUserPreferencesRepository(dataStore(backgroundScope))
        assertEquals(UserPreferences(), repo.preferences.first())
    }

    @Test
    fun settingsPersist() = runTest {
        val repo = DataStoreUserPreferencesRepository(dataStore(backgroundScope))
        repo.setThemeMode(ThemeMode.DAY)
        repo.setDrivingMode(DrivingMode.PARKED)
        repo.setReduceMotion(true)
        repo.setDashboardWidgets(listOf(DashboardWidget.MEDIA, DashboardWidget.NAVIGATION, DashboardWidget.MEDIA))
        repo.setActiveVehicle(7)
        val p = repo.preferences.first()
        assertEquals(ThemeMode.DAY, p.themeMode)
        assertEquals(DrivingMode.PARKED, p.drivingMode)
        assertEquals(true, p.reduceMotion)
        assertEquals(listOf(DashboardWidget.MEDIA, DashboardWidget.NAVIGATION), p.dashboardWidgets)
        assertEquals(7L, p.activeVehicleId)
    }

    @Test
    fun allWidgetsRemovedStaysEmpty() = runTest {
        val repo = DataStoreUserPreferencesRepository(dataStore(backgroundScope))
        repo.setDashboardWidgets(emptyList())
        assertEquals(emptyList<DashboardWidget>(), repo.preferences.first().dashboardWidgets)
    }

    @Test
    fun corruptValuesFallBackToDefaults() = runTest {
        val ds = dataStore(backgroundScope)
        ds.edit {
            it[stringPreferencesKey("theme_mode")] = "PURPLE"
            it[stringPreferencesKey("dashboard_widgets")] = "NAVIGATION,UNKNOWN"
        }
        val p = DataStoreUserPreferencesRepository(ds).preferences.first()
        assertEquals(ThemeMode.NIGHT, p.themeMode)
        assertEquals(listOf(DashboardWidget.NAVIGATION), p.dashboardWidgets)
    }

    @Test
    fun resetRestoresDefaults() = runTest {
        val repo = DataStoreUserPreferencesRepository(dataStore(backgroundScope))
        repo.setThemeMode(ThemeMode.DAY)
        repo.setActiveVehicle(3)
        repo.reset()
        assertEquals(UserPreferences(), repo.preferences.first())
    }
}
