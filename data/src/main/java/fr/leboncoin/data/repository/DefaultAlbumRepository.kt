package fr.leboncoin.data.repository

import android.util.Log
import fr.leboncoin.data.local.AlbumRow
import fr.leboncoin.data.local.TrackDao
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.local.retryWhileUnreadable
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
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.HttpURLConnection.HTTP_NOT_MODIFIED
import javax.inject.Inject

/** The database is the single source of truth. The network only refreshes it. */
internal class DefaultAlbumRepository @Inject constructor(
    private val albumApiService: AlbumApiService,
    private val trackDao: TrackDao,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>> = trackDao.observeAlbums()
        .distinctUntilChanged()
        .map { albums -> albums.map(AlbumRow::toDomain) }
        // At start, looks like nothing is saved: the refresh fails too, so the screen shows an error, not a wait.
        .retryWhileUnreadable { emit(emptyList()) }

    override fun observeTracks(): Flow<List<Track>> = trackDao.observeAll()
        .distinctUntilChanged()
        .map { tracks -> tracks.map(TrackEntity::toDomain) }
        .retryWhileUnreadable()
        .flowOn(Dispatchers.Default)

    override fun observeTrack(id: Int): Flow<Track?> = trackDao.observeById(id)
        .distinctUntilChanged()
        .map { it?.toDomain() }
        .retryWhileUnreadable()

    override fun observeTracks(albumId: Int): Flow<List<Track>> = trackDao.observeByAlbumId(albumId)
        .distinctUntilChanged()
        .map { tracks -> tracks.map(TrackEntity::toDomain) }
        .retryWhileUnreadable()

    override suspend fun refreshAlbums(): Result<Int> = withContext(Dispatchers.Default) {
        try {
            val response = albumApiService.getTracks(etag = trackDao.feedEtag())
            if (response.code() == HTTP_NOT_MODIFIED) {
                // The saved tracks are the current ones, so nothing is written.
                Result.success(trackDao.count())
            } else {
                val feed = response.requireBody()
                val tracks = feed.tracks.map { it.toEntity() }.distinctBy { it.id }
                val leftOut = feed.brokenCount + feed.tracks.size - tracks.size
                if (leftOut > 0) Log.w(TAG, "Left out $leftOut broken or repeated tracks")
                // More likely a mistake of the server than the end of all albums.
                if (tracks.isEmpty() && (leftOut > 0 || trackDao.count() > 0)) {
                    throw IOException("The feed has no usable track")
                }
                trackDao.replaceAll(tracks, etag = response.headers()["ETag"])
                Result.success(tracks.size)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Albums could not be refreshed", e)
            Result.failure(e)
        }
    }

    private fun <T> Response<T>.requireBody(): T = body() ?: throw HttpException(this)

    private companion object {
        const val TAG = "AlbumRepository"
    }
}
