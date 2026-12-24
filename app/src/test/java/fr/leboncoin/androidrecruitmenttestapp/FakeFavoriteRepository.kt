package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeFavoriteRepository : FavoriteRepository {
    val ids = MutableStateFlow(emptySet<Int>())

    override fun observeFavoriteIds() = ids

    override fun observeFavoriteTracks() = throw NotImplementedError("Not used yet")

    override suspend fun setFavorite(id: Int, isFavorite: Boolean) {
        ids.value = if (isFavorite) ids.value + id else ids.value - id
    }
}
