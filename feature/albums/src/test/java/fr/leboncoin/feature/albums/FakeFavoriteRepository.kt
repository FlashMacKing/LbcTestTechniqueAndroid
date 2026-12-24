package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeFavoriteRepository(private val tracks: List<Track> = emptyList()) : FavoriteRepository {
    val ids = MutableStateFlow(emptySet<Int>())
    var canSave = true

    override fun observeFavoriteIds() = ids

    override fun observeFavoriteTracks() = ids.map { ids -> tracks.filter { it.id in ids } }

    override suspend fun setFavorite(id: Int, isFavorite: Boolean) {
        if (canSave) ids.value = if (isFavorite) ids.value + id else ids.value - id
    }
}
