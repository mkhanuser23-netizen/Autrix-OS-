package com.autrix.feature.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autrix.core.data.repo.DestinationRepository
import com.autrix.core.model.SavedDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class NavViewModel @Inject constructor(
    private val destinations: DestinationRepository,
    private val clock: () -> Long,
) : ViewModel() {

    val recent: StateFlow<List<SavedDestination>> =
        destinations.observeRecent(8).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<SavedDestination>> =
        destinations.observeFavorites().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Records a destination as recently used. Re-using an existing one updates it instead of adding a duplicate. */
    fun recordUse(query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        val existing = (favorites.value + recent.value).firstOrNull { it.label.equals(text, ignoreCase = true) }
        viewModelScope.launch {
            destinations.save(existing?.copy(lastUsedAt = clock()) ?: SavedDestination(label = text, address = text, lastUsedAt = clock()))
        }
    }

    fun toggleFavorite(destination: SavedDestination) {
        viewModelScope.launch { destinations.save(destination.copy(isFavorite = !destination.isFavorite)) }
    }

    fun remove(destination: SavedDestination) {
        viewModelScope.launch { destinations.delete(destination.id) }
    }
}
