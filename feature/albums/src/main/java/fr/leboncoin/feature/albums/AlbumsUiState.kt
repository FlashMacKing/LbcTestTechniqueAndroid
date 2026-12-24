package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Track

data class AlbumsUiState(
    val content: AlbumsContent = AlbumsContent.Loading,
    val isRefreshing: Boolean = false,
)

sealed interface AlbumsContent {

    /** Saved albums are being read, or nothing is saved and the first load is running. */
    data object Loading : AlbumsContent

    /** Nothing is saved and the load failed. */
    data object Error : AlbumsContent

    /** The load succeeded with no albums. */
    data object Empty : AlbumsContent

    /** [albums] is empty when no title matches [query], or when [onlyFavorites] is on and there are no favourites. */
    data class Albums(
        val albums: List<Track>,
        val updateFailed: Boolean,
        val favoriteIds: Set<Int> = emptySet(),
        val onlyFavorites: Boolean = false,
        val query: String = "",
    ) : AlbumsContent
}
