package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

internal class FakeFavoriteRepository(private val tracks: Flow<List<Track>>) : FavoriteRepository {
    val ids = MutableStateFlow(emptySet<Int>())

    override fun observeFavoriteIds() = ids

    override fun observeFavoriteTracks() = combine(tracks, ids) { tracks, ids -> tracks.filter { it.id in ids } }

    override suspend fun setFavorite(id: Int, isFavorite: Boolean) {
        ids.value = if (isFavorite) ids.value + id else ids.value - id
    }
}
