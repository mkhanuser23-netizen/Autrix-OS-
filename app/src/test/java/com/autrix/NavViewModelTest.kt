package com.autrix

import com.autrix.core.data.repo.DestinationRepository
import com.autrix.core.model.SavedDestination
import com.autrix.feature.nav.NavViewModel
import com.autrix.feature.nav.Place
import com.autrix.feature.nav.PlaceSearch
import com.autrix.feature.nav.SearchState
import com.autrix.feature.nav.parseNominatim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeDestinations : DestinationRepository {
    val all = MutableStateFlow<List<SavedDestination>>(emptyList())
    private var nextId = 1L
    override fun observeRecent(limit: Int) = all.map { l -> l.sortedByDescending { it.lastUsedAt }.take(limit) }
    override fun observeFavorites() = all.map { l -> l.filter { it.isFavorite }.sortedBy { it.label } }
    override suspend fun save(destination: SavedDestination): Result<Long> {
        val errors = destination.validate()
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString()))
        val id = if (destination.id == 0L) nextId++ else destination.id
        all.update { l -> l.filterNot { it.id == id } + destination.copy(id = id) }
        return Result.success(id)
    }
    override suspend fun delete(id: Long) = all.update { l -> l.filterNot { it.id == id } }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NavViewModelTest {
    private val repo = FakeDestinations()
    private var now = 1_000L
    private lateinit var vm: NavViewModel
    private var searchResult: Result<List<Place>> = Result.success(emptyList())
    private val search = object : PlaceSearch {
        override suspend fun search(query: String) = searchResult.getOrThrow()
    }

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = NavViewModel(repo, search) { now }
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun reusingADestinationUpdatesInsteadOfDuplicating() {
        vm.recordUse("Corniche Road")
        now = 2_000L
        vm.recordUse("  corniche road ")
        assertEquals(1, repo.all.value.size)
        assertEquals(2_000L, repo.all.value.single().lastUsedAt)
    }

    @Test
    fun blankInputIsIgnored() {
        vm.recordUse("   ")
        assertTrue(repo.all.value.isEmpty())
    }

    @Test
    fun favoritesToggle() {
        vm.recordUse("Home")
        val d = vm.recent.value.single()
        vm.toggleFavorite(d)
        assertEquals(listOf("Home"), vm.favorites.value.map { it.label })
        vm.toggleFavorite(vm.favorites.value.single())
        assertTrue(vm.favorites.value.isEmpty())
    }

    @Test
    fun searchResultsAndFailure() {
        searchResult = Result.success(listOf(Place("Louvre Abu Dhabi", "Saadiyat", 24.53, 54.39)))
        vm.search("louvre")
        assertEquals(1, (vm.search.value as SearchState.Results).places.size)
        searchResult = Result.failure(java.io.IOException("offline"))
        vm.search("louvre")
        assertTrue(vm.search.value is SearchState.Failed)
    }

    @Test
    fun pickingAResultSavesItsCoordinates() {
        vm.recordUse(Place("Louvre Abu Dhabi", "Saadiyat", 24.53, 54.39))
        val saved = repo.all.value.single()
        assertEquals(24.53, saved.latitude!!, 0.0001)
        assertEquals(54.39, saved.longitude!!, 0.0001)
    }

    @Test
    fun nominatimParsingSkipsBadCoordinates() {
        val body = """[{"display_name":"Corniche Road, Abu Dhabi","lat":"24.47","lon":"54.33","name":"Corniche Road"},
            {"display_name":"Broken","lat":"x","lon":"1"},{"display_name":"Out of range","lat":"95","lon":"1"}]"""
        val places = parseNominatim(body)
        assertEquals(1, places.size)
        assertEquals("Corniche Road", places[0].label)
    }
}
