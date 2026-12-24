package fr.leboncoin.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val removedId = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<FavoritesUiState> =
        combine(favoriteRepository.observeFavoriteTracks(), removedId) { tracks, removedId ->
            FavoritesUiState(
                tracks = tracks,
                // Not offered when the removal could not be saved, or the user added the track again.
                removedId = removedId.takeIf { id -> tracks.none { it.id == id } },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = FavoritesUiState(),
        )

    fun remove(id: Int) {
        removedId.value = id
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite = false) }
    }

    fun undoRemove() {
        val id = removedId.value ?: return
        removedId.value = null
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite = true) }
    }

    /** The time to undo is over. */
    fun forgetRemoved() {
        removedId.value = null
    }
}
