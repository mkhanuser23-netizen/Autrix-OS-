package com.autrix

import com.autrix.core.data.prefs.UserPreferencesRepository
import com.autrix.core.model.DashboardWidget
import com.autrix.core.model.DrivingMode
import com.autrix.core.model.ThemeMode
import com.autrix.core.model.UserPreferences
import com.autrix.ui.RootViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {
    private lateinit var repo: FakePreferencesRepository
    private lateinit var vm: RootViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = FakePreferencesRepository()
        vm = RootViewModel(repo)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun stateReflectsRepository() {
        assertTrue(vm.state.value.loaded)
        assertEquals(UserPreferences(), vm.state.value.preferences)
    }

    @Test
    fun toggleThemeFlipsWhatIsOnScreen() {
        vm.toggleTheme(currentlyNight = true)
        assertEquals(ThemeMode.DAY, repo.state.value.themeMode)
        vm.toggleTheme(currentlyNight = false)
        assertEquals(ThemeMode.NIGHT, repo.state.value.themeMode)
    }

    @Test
    fun layoutIsLockedWhileDriving() {
        vm.toggleWidget(DashboardWidget.WEATHER)
        assertEquals(DashboardWidget.Default, repo.state.value.dashboardWidgets)
        vm.resetPreferences()
        vm.setThemeMode(ThemeMode.DAY)
        vm.resetPreferences()
        assertEquals(ThemeMode.DAY, repo.state.value.themeMode)
    }

    @Test
    fun widgetsToggleWhenParked() {
        vm.toggleDrivingMode()
        assertEquals(DrivingMode.PARKED, vm.state.value.preferences.drivingMode)
        vm.toggleWidget(DashboardWidget.VEHICLE)
        assertEquals(DashboardWidget.Default + DashboardWidget.VEHICLE, repo.state.value.dashboardWidgets)
        vm.toggleWidget(DashboardWidget.MEDIA)
        assertEquals(listOf(DashboardWidget.NAVIGATION, DashboardWidget.INSTRUMENT, DashboardWidget.WEATHER, DashboardWidget.VEHICLE), repo.state.value.dashboardWidgets)
    }

    @Test
    fun reorderPanelsOnlyWhenParked() {
        repo.state.value = com.autrix.core.model.UserPreferences(
            drivingMode = com.autrix.core.model.DrivingMode.PARKED,
            dashboardWidgets = listOf(com.autrix.core.model.DashboardWidget.NAVIGATION, com.autrix.core.model.DashboardWidget.MEDIA),
        )
        vm.moveWidget(com.autrix.core.model.DashboardWidget.MEDIA, -1)
        org.junit.Assert.assertEquals(
            listOf(com.autrix.core.model.DashboardWidget.MEDIA, com.autrix.core.model.DashboardWidget.NAVIGATION),
            repo.state.value.dashboardWidgets,
        )
        repo.state.value = repo.state.value.copy(drivingMode = com.autrix.core.model.DrivingMode.DRIVING)
        vm.moveWidget(com.autrix.core.model.DashboardWidget.MEDIA, 1)
        org.junit.Assert.assertEquals(com.autrix.core.model.DashboardWidget.MEDIA, repo.state.value.dashboardWidgets.first())
    }
}
