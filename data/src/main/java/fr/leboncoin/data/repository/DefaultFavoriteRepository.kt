package fr.leboncoin.data.repository

import android.database.sqlite.SQLiteException
import android.util.Log
import fr.leboncoin.data.local.FavoriteDao
import fr.leboncoin.data.local.FavoriteEntity
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.local.retryWhileUnreadable
import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.domain.repository.FavoriteRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class DefaultFavoriteRepository @Inject constructor(
    private val favoriteDao: FavoriteDao,
) : FavoriteRepository {

    override fun observeFavoriteIds() = favoriteDao.observeIds()
        .map { it.toSet() }
        .retryWhileUnreadable()

    override fun observeFavoriteTracks() = favoriteDao.observeTracks()
        .distinctUntilChanged()
        .map { tracks -> tracks.map(TrackEntity::toDomain) }
        .retryWhileUnreadable()

    /** Not cancellable: leaving the screen just after a tap must not lose the favourite. */
    override suspend fun setFavorite(id: Int, isFavorite: Boolean) = withContext(NonCancellable) {
        try {
            if (isFavorite) favoriteDao.add(FavoriteEntity(id)) else favoriteDao.remove(id)
        } catch (e: SQLiteException) {
            Log.w(TAG, "Favourite could not be saved", e)
            Unit
        }
    }

    private companion object {
        const val TAG = "FavoriteRepository"
    }
}
