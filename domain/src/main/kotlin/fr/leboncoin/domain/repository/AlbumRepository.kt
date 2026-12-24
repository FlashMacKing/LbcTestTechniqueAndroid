package fr.leboncoin.domain.repository

import fr.leboncoin.domain.model.Album
import kotlinx.coroutines.flow.Flow

interface AlbumRepository {

    /** Saved albums, ordered by id. Emits again after each change. */
    fun observeAlbums(): Flow<List<Album>>

    /** One saved album, or null when it is not saved. Emits again when it changes. */
    fun observeAlbum(id: Int): Flow<Album?>

    /** Saved tracks of one album, ordered by id. Emits again after each change. */
    fun observeTracks(albumId: Int): Flow<List<Album>>

    /**
     * Replaces the saved albums with the latest ones.
     *
     * Returns how many albums were received. On failure, the saved albums are kept.
     */
    suspend fun refreshAlbums(): Result<Int>
}
