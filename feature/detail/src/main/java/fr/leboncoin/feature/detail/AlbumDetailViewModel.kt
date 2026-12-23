package fr.leboncoin.feature.detail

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
class AlbumDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    albumRepository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<AlbumDetailDestination>().id

    val uiState: StateFlow<AlbumDetailUiState> =
        combine(
            albumRepository.observeAlbum(id),
            favoriteRepository.observeFavoriteIds(),
        ) { album, favoriteIds ->
            if (album == null) {
                AlbumDetailUiState.NotFound
            } else {
                AlbumDetailUiState.Content(album, isFavorite = id in favoriteIds)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AlbumDetailUiState.Loading,
        )

    fun setFavorite(isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
