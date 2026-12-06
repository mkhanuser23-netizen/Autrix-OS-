package com.autrix.core.data

import androidx.room.Room
import com.autrix.core.data.db.AutrixDatabase
import com.autrix.core.data.repo.RoomDestinationRepository
import com.autrix.core.data.repo.RoomVehicleRepository
import com.autrix.core.model.SavedDestination
import com.autrix.core.model.VehicleProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Runs the real Room database (in memory) through the repositories. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomRepositoriesTest {
    private lateinit var db: AutrixDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AutrixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun close() = db.close()

    @Test fun vehiclesRoundTripAndValidate() = runTest {
        val repo = RoomVehicleRepository(db.vehicleDao())
        val id = repo.save(VehicleProfile(name = "My car", make = "Nissan", model = "Patrol", year = 2022)).getOrThrow()
        assertEquals(listOf("My car"), repo.observeAll().first().map { it.name })
        assertTrue(repo.save(VehicleProfile(name = " ")).isFailure)
        repo.save(VehicleProfile(id = id, name = "Family car")).getOrThrow()
        assertEquals(listOf("Family car"), repo.observeAll().first().map { it.name })
        repo.delete(id)
        assertTrue(repo.observeAll().first().isEmpty())
    }

    @Test fun destinationsOrderedByRecentUseWithFavorites() = runTest {
        val repo = RoomDestinationRepository(db.destinationDao())
        repo.save(SavedDestination(label = "Office", address = "Office", lastUsedAt = 100)).getOrThrow()
        val home = repo.save(SavedDestination(label = "Home", address = "Home", latitude = 24.4, longitude = 54.4, lastUsedAt = 300)).getOrThrow()
        repo.save(SavedDestination(label = "Gym", address = "Gym", lastUsedAt = 200)).getOrThrow()
        assertEquals(listOf("Home", "Gym"), repo.observeRecent(2).first().map { it.label })
        val saved = repo.observeRecent().first().first { it.id == home }
        repo.save(saved.copy(isFavorite = true)).getOrThrow()
        assertEquals(listOf("Home"), repo.observeFavorites().first().map { it.label })
        assertEquals(24.4, repo.observeFavorites().first().single().latitude!!, 0.0001)
        assertTrue(repo.save(SavedDestination(label = "Bad", address = "x", latitude = 120.0, longitude = 1.0)).isFailure)
    }
}
