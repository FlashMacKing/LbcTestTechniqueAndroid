package fr.leboncoin.domain.repository

import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.flow.Flow

/** Favourites are kept apart from the tracks, so an album update cannot erase them. */
interface FavoriteRepository {

    /** Ids of the favourite tracks. Emits again after each change. */
    fun observeFavoriteIds(): Flow<Set<Int>>

    /** Favourite tracks, ordered by id. One that is missing from the saved tracks is left out until it returns. */
    fun observeFavoriteTracks(): Flow<List<Track>>

    /** Adds or removes a favourite. Nothing changes when it cannot be saved. */
    suspend fun setFavorite(id: Int, isFavorite: Boolean)
}
