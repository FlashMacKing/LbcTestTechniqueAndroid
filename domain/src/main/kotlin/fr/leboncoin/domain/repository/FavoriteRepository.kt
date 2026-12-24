package fr.leboncoin.domain.repository

import kotlinx.coroutines.flow.Flow

/** Favourites are kept apart from the tracks, so an album update cannot erase them. */
interface FavoriteRepository {

    /** Ids of the favourite tracks. Emits again after each change. */
    fun observeFavoriteIds(): Flow<Set<Int>>

    /** Adds or removes a favourite. Nothing changes when it cannot be saved. */
    suspend fun setFavorite(id: Int, isFavorite: Boolean)
}
