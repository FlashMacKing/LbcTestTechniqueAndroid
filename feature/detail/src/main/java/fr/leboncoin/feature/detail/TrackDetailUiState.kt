package fr.leboncoin.feature.detail

import fr.leboncoin.domain.model.Track

sealed interface TrackDetailUiState {

    /** The saved track is being read. */
    data object Loading : TrackDetailUiState

    /** The track is not saved, or an update removed it. */
    data object NotFound : TrackDetailUiState

    /** [otherTracks] are the tracks of the same album, without [track] itself. */
    data class Content(
        val track: Track,
        val isFavorite: Boolean,
        val otherTracks: List<Track> = emptyList(),
    ) : TrackDetailUiState
}
