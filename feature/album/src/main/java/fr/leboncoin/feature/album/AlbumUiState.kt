package fr.leboncoin.feature.album

import fr.leboncoin.domain.model.Track

sealed interface AlbumUiState {

    /** The saved tracks are being read. */
    data object Loading : AlbumUiState

    /** The album is not saved, or an update removed it. */
    data object NotFound : AlbumUiState

    data class Content(val tracks: List<Track>, val favoriteIds: Set<Int>) : AlbumUiState
}
