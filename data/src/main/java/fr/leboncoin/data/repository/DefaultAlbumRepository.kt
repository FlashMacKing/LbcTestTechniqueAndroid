package fr.leboncoin.data.repository

import android.util.Log
import fr.leboncoin.data.local.AlbumDao
import fr.leboncoin.data.local.AlbumEntity
import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.data.mapper.toEntity
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The database is the single source of truth. The network only refreshes it. */
internal class DefaultAlbumRepository @Inject constructor(
    private val albumApiService: AlbumApiService,
    private val albumDao: AlbumDao,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>> = albumDao.observeAll()
        .distinctUntilChanged()
        .map { albums -> albums.map(AlbumEntity::toDomain) }
        .flowOn(Dispatchers.Default)

    override fun observeAlbum(id: Int): Flow<Album?> = albumDao.observeById(id)
        .distinctUntilChanged()
        .map { it?.toDomain() }

    override fun observeTracks(albumId: Int): Flow<List<Album>> = albumDao.observeByAlbumId(albumId)
        .distinctUntilChanged()
        .map { tracks -> tracks.map(AlbumEntity::toDomain) }

    override suspend fun refreshAlbums(): Result<Int> = withContext(Dispatchers.Default) {
        try {
            val albums = albumApiService.getAlbums().map { it.toEntity() }
            albumDao.replaceAll(albums)
            Result.success(albums.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Albums could not be refreshed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "AlbumRepository"
    }
}
