package fr.leboncoin.domain.repository

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface AlbumRepository {

    /** Saved albums, ordered by id. Emits again after each change. */
    fun observeAlbums(): Flow<List<Album>>

    /** Every saved track, ordered by id. Emits again after each change. */
    fun observeTracks(): Flow<List<Track>>

    /** Saved tracks of one album, ordered by id. Emits again after each change. */
    fun observeTracks(albumId: Int): Flow<List<Track>>

    /** One saved track, or null when it is not saved. Emits again when it changes. */
    fun observeTrack(id: Int): Flow<Track?>

    /**
     * Replaces the saved albums with the latest ones, or keeps them when nothing changed.
     *
     * Returns how many tracks the feed holds. On failure, the saved albums are kept.
     */
    suspend fun refreshAlbums(): Result<Int>
}
