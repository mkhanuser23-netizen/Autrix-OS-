package com.autrix.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun themeModeResolvesAgainstSystem() {
        assertTrue(ThemeMode.NIGHT.resolveNight(systemIsNight = false))
        assertFalse(ThemeMode.DAY.resolveNight(systemIsNight = true))
        assertTrue(ThemeMode.AUTO.resolveNight(systemIsNight = true))
        assertFalse(ThemeMode.AUTO.resolveNight(systemIsNight = false))
    }

    @Test
    fun defaultsAreSafe() {
        val prefs = UserPreferences()
        assertEquals(DrivingMode.DRIVING, prefs.drivingMode)
        assertEquals(DashboardWidget.Default, prefs.dashboardWidgets)
    }

    @Test
    fun vehicleValidation() {
        assertTrue(VehicleProfile(name = "My car", year = 2022).validate().isEmpty())
        assertEquals(listOf("Name is required"), VehicleProfile(name = " ").validate())
        assertEquals(1, VehicleProfile(name = "x".repeat(41)).validate().size)
        assertEquals(listOf("Year must be between 1900 and 2100"), VehicleProfile(name = "Car", year = 1800).validate())
    }

    @Test
    fun destinationValidation() {
        assertTrue(SavedDestination(label = "Home", address = "").validate().isEmpty())
        assertTrue(SavedDestination(label = "A", address = "", latitude = 24.4, longitude = 54.4).validate().isEmpty())
        assertEquals(1, SavedDestination(label = "A", address = "", latitude = 24.4).validate().size)
        assertEquals(1, SavedDestination(label = "A", address = "", latitude = 95.0, longitude = 0.0).validate().size)
    }
}
