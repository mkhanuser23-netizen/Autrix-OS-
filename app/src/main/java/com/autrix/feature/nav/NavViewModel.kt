package com.autrix.feature.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autrix.core.data.repo.DestinationRepository
import com.autrix.core.model.SavedDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SearchState {
    data object Idle : SearchState
    data class Searching(val query: String) : SearchState
    data class Results(val query: String, val places: List<Place>) : SearchState
    data class Failed(val query: String) : SearchState
}

fun SavedDestination.toPlace() = Place(label, address, latitude, longitude)

@HiltViewModel
class NavViewModel @Inject constructor(
    private val destinations: DestinationRepository,
    private val placeSearch: PlaceSearch,
    private val clock: () -> Long,
) : ViewModel() {

    val recent: StateFlow<List<SavedDestination>> =
        destinations.observeRecent(8).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<SavedDestination>> =
        destinations.observeFavorites().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _search = MutableStateFlow<SearchState>(SearchState.Idle)
    val search: StateFlow<SearchState> = _search.asStateFlow()
    private var searchJob: Job? = null

    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        _search.value = SearchState.Searching(q)
        searchJob = viewModelScope.launch {
            _search.value = try {
                SearchState.Results(q, placeSearch.search(q))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchState.Failed(q)
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _search.value = SearchState.Idle
    }

    /** Records a destination as recently used. Re-using an existing one updates it instead of adding a duplicate. */
    fun recordUse(place: Place) {
        val text = place.label.trim()
        if (text.isEmpty()) return
        val existing = (favorites.value + recent.value).firstOrNull { it.label.equals(text, ignoreCase = true) }
        viewModelScope.launch {
            destinations.save(
                existing?.copy(
                    lastUsedAt = clock(),
                    latitude = place.lat ?: existing.latitude,
                    longitude = if (place.lat != null) place.lon else existing.longitude,
                ) ?: SavedDestination(label = text, address = place.address, latitude = place.lat, longitude = place.lon, lastUsedAt = clock()),
            )
        }
    }

    fun recordUse(query: String) = recordUse(Place(query.trim(), query.trim()))

    fun toggleFavorite(destination: SavedDestination) {
        viewModelScope.launch { destinations.save(destination.copy(isFavorite = !destination.isFavorite)) }
    }

    fun remove(destination: SavedDestination) {
        viewModelScope.launch { destinations.delete(destination.id) }
    }
}
