package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Track

/** [tracks] is null until the favourites are read. [removedId] is the one that can still be brought back. */
data class FavoritesUiState(
    val tracks: List<Track>? = null,
    val removedId: Int? = null,
)
