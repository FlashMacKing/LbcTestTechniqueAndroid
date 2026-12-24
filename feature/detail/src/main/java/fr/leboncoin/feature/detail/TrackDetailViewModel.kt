package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TrackDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val albumRepository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<TrackDetailDestination>().id

    val uiState: StateFlow<TrackDetailUiState> =
        albumRepository.observeTrack(id).flatMapLatest { track ->
            if (track == null) flowOf(TrackDetailUiState.NotFound) else observeContent(track)
        }.stateIn(
            scope = viewModelScope,
            // Keeps following the database behind another track, so this one never returns with an old heart.
            started = SharingStarted.Lazily,
            initialValue = TrackDetailUiState.Loading,
        )

    fun setFavorite(isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }

    private fun observeContent(track: Track) = combine(
        albumRepository.observeTracks(track.albumId),
        favoriteRepository.observeFavoriteIds(),
    ) { tracks, favoriteIds ->
        TrackDetailUiState.Content(
            track = track,
            isFavorite = id in favoriteIds,
            otherTracks = tracks.filter { it.id != id },
        )
    }
}
