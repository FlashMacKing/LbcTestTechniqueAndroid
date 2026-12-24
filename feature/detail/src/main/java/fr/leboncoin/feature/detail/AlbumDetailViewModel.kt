package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Album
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
class AlbumDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val albumRepository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<AlbumDetailDestination>().id

    val uiState: StateFlow<AlbumDetailUiState> =
        albumRepository.observeAlbum(id).flatMapLatest { album ->
            if (album == null) flowOf(AlbumDetailUiState.NotFound) else observeContent(album)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AlbumDetailUiState.Loading,
        )

    fun setFavorite(isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }

    private fun observeContent(album: Album) = combine(
        albumRepository.observeTracks(album.albumId),
        favoriteRepository.observeFavoriteIds(),
    ) { tracks, favoriteIds ->
        AlbumDetailUiState.Content(
            album = album,
            isFavorite = id in favoriteIds,
            otherTracks = tracks.filter { it.id != id },
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
