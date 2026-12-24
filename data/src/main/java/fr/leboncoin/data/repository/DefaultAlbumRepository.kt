package fr.leboncoin.data.repository

import android.util.Log
import fr.leboncoin.data.local.AlbumRow
import fr.leboncoin.data.local.TrackDao
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.data.mapper.toEntity
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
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
    private val trackDao: TrackDao,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>> = trackDao.observeAlbums()
        .distinctUntilChanged()
        .map { albums -> albums.map(AlbumRow::toDomain) }

    override fun observeTracks(): Flow<List<Track>> = trackDao.observeAll()
        .distinctUntilChanged()
        .map { tracks -> tracks.map(TrackEntity::toDomain) }
        .flowOn(Dispatchers.Default)

    override fun observeTrack(id: Int): Flow<Track?> = trackDao.observeById(id)
        .distinctUntilChanged()
        .map { it?.toDomain() }

    override fun observeTracks(albumId: Int): Flow<List<Track>> = trackDao.observeByAlbumId(albumId)
        .distinctUntilChanged()
        .map { tracks -> tracks.map(TrackEntity::toDomain) }

    override suspend fun refreshAlbums(): Result<Int> = withContext(Dispatchers.Default) {
        try {
            val tracks = albumApiService.getAlbums().map { it.toEntity() }
            trackDao.replaceAll(tracks)
            Result.success(tracks.size)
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
