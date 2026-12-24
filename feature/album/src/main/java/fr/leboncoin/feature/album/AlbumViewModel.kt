package fr.leboncoin.feature.album

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    albumRepository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    val albumId = savedStateHandle.toRoute<AlbumDestination>().id

    val uiState: StateFlow<AlbumUiState> =
        combine(
            albumRepository.observeTracks(albumId),
            favoriteRepository.observeFavoriteIds(),
        ) { tracks, favoriteIds ->
            if (tracks.isEmpty()) AlbumUiState.NotFound else AlbumUiState.Content(tracks, favoriteIds)
        }.stateIn(
            scope = viewModelScope,
            // Keeps following the database behind a track, so the list never returns with an old heart.
            started = SharingStarted.Lazily,
            initialValue = AlbumUiState.Loading,
        )

    fun setFavorite(id: Int, isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }
}
