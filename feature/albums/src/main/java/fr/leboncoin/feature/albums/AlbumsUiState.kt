package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track

/** [isRefreshing] is true only for an update the user asked for. Those at start and on return are silent. */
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

    /** [search] is null while the user is not searching. */
    data class Loaded(
        val albums: List<Album>,
        val updateFailed: Boolean,
        val search: SearchResults? = null,
    ) : AlbumsContent
}

/** [tracks] is empty when no title matches [query]. */
data class SearchResults(
    val query: String,
    val tracks: List<Track>,
    val favoriteIds: Set<Int> = emptySet(),
)
