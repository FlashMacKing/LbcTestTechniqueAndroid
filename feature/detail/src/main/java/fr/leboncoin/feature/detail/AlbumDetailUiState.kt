package fr.leboncoin.feature.detail

import fr.leboncoin.domain.model.Album

sealed interface AlbumDetailUiState {

    /** The saved album is being read. */
    data object Loading : AlbumDetailUiState

    /** The album is not saved, or an update removed it. */
    data object NotFound : AlbumDetailUiState

    data class Content(val album: Album, val isFavorite: Boolean) : AlbumDetailUiState
}
