package fr.leboncoin.data.repository

import fr.leboncoin.data.local.AlbumRow
import fr.leboncoin.data.local.FeedVersionEntity
import fr.leboncoin.data.local.TrackDao
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.FeedDto
import fr.leboncoin.data.remote.model.TrackDto
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.Headers.Companion.headersOf
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class DefaultAlbumRepositoryTest {

    private val dao = FakeTrackDao()
    private val sentEtags = mutableListOf<String?>()

    @Test
    fun `a refresh saves the received tracks and returns their count`() = runTest {
        val repository = repository { listOf(dto(7), dto(8)) }

        val result = repository.refreshAlbums()

        assertEquals(Result.success(2), result)
        assertEquals(listOf(track(7), track(8)), repository.observeTracks().first())
    }

    @Test
    fun `observes one track until an update removes it`() = runTest {
        repository { listOf(dto(7), dto(8)) }.refreshAlbums()
        val repository = repository { listOf(dto(7)) }

        assertEquals(track(8), repository.observeTrack(8).first())
        repository.refreshAlbums()

        assertEquals(null, repository.observeTrack(8).first())
    }

    @Test
    fun `observes the tracks of one album`() = runTest {
        val repository = repository { listOf(dto(7), dto(8), dto(9).copy(albumId = 3)) }
        repository.refreshAlbums()

        assertEquals(listOf(track(7), track(8)), repository.observeTracks(albumId = 2).first())
    }

    @Test
    fun `observes the albums`() = runTest {
        val repository = repository { listOf(dto(7), dto(8), dto(9).copy(albumId = 3)) }
        repository.refreshAlbums()

        assertEquals(
            listOf(Album(id = 2, trackCount = 2, coverUrl = "small"), Album(id = 3, trackCount = 1, coverUrl = "small")),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `a failed refresh returns the error and keeps the saved tracks`() = runTest {
        val error = IOException("offline")
        repository { listOf(dto(1)) }.refreshAlbums()
        val repository = repository { throw error }

        val result = repository.refreshAlbums()

        assertEquals(Result.failure<Int>(error), result)
        assertEquals(listOf(track(1)), repository.observeTracks().first())
    }

    @Test
    fun `a cancelled refresh stays cancelled`() {
        val repository = repository { throw CancellationException() }

        assertThrows(CancellationException::class.java) {
            runBlocking { repository.refreshAlbums() }
        }
    }

    @Test
    fun `an unchanged feed is not downloaded again, and counts as a success`() = runTest {
        repository { listOf(dto(7), dto(8)) }.refreshAlbums()
        val repository = repositoryAnswering { notModified() }

        val result = repository.refreshAlbums()

        assertEquals(listOf(null, "etag"), sentEtags)
        // Not 0, which would mean that the feed is empty.
        assertEquals(Result.success(2), result)
        assertEquals(listOf(track(7), track(8)), repository.observeTracks().first())
        assertEquals("nothing is written", 1, dao.replaceCount)
    }

    @Test
    fun `a changed feed replaces the tracks, and its etag is sent next time`() = runTest {
        repository { listOf(dto(7)) }.refreshAlbums()
        val repository = repositoryAnswering { ok(listOf(dto(7), dto(8)), etag = "new") }

        assertEquals(Result.success(2), repository.refreshAlbums())
        repository.refreshAlbums()

        assertEquals(listOf(null, "etag", "new"), sentEtags)
        assertEquals(listOf(track(7), track(8)), repository.observeTracks().first())
    }

    @Test
    fun `a server without etags is asked for the whole feed each time`() = runTest {
        val repository = repositoryAnswering { ok(listOf(dto(7)), etag = null) }

        repository.refreshAlbums()
        repository.refreshAlbums()

        assertEquals(listOf<String?>(null, null), sentEtags)
    }

    @Test
    fun `a server error is a failure, and keeps the tracks and the etag`() = runTest {
        repository { listOf(dto(7)) }.refreshAlbums()
        val repository = repositoryAnswering { Response.error(500, "".toResponseBody()) }

        val result = repository.refreshAlbums()

        assertEquals(500, (result.exceptionOrNull() as HttpException).code())
        assertEquals(listOf(track(7)), repository.observeTracks().first())
        assertEquals("etag", dao.feedEtag())
    }

    @Test
    fun `an empty feed is a failure when tracks are saved, and keeps them`() = runTest {
        repository { listOf(dto(7)) }.refreshAlbums()
        val repository = repositoryAnswering { ok(emptyList(), etag = "empty") }

        val result = repository.refreshAlbums()

        assertEquals(true, result.isFailure)
        assertEquals(listOf(track(7)), repository.observeTracks().first())
        assertEquals("etag", dao.feedEtag())
    }

    @Test
    fun `a broken or repeated track is left out, and the others are saved`() = runTest {
        val repository = repositoryAnswering { ok(listOf(dto(7), dto(7), dto(9)), etag = "etag", brokenCount = 1) }

        assertEquals(Result.success(2), repository.refreshAlbums())
        assertEquals(listOf(track(7), track(9)), repository.observeTracks().first())
    }

    @Test
    fun `a feed with only broken tracks is a failure, even when nothing is saved`() = runTest {
        val repository = repositoryAnswering { ok(emptyList(), etag = "etag", brokenCount = 1) }

        assertEquals(true, repository.refreshAlbums().isFailure)
    }

    @Test
    fun `an empty feed is a success when nothing is saved`() = runTest {
        val repository = repositoryAnswering { ok(emptyList(), etag = "empty") }

        assertEquals(Result.success(0), repository.refreshAlbums())
    }

    private fun repository(feed: () -> List<TrackDto>) = repositoryAnswering { ok(feed(), etag = "etag") }

    private fun repositoryAnswering(respond: () -> Response<FeedDto>) = DefaultAlbumRepository(
        albumApiService = object : AlbumApiService {
            override suspend fun getTracks(etag: String?): Response<FeedDto> {
                sentEtags += etag
                return respond()
            }
        },
        trackDao = dao,
    )

    private fun ok(tracks: List<TrackDto>, etag: String?, brokenCount: Int = 0): Response<FeedDto> =
        Response.success(FeedDto(tracks, brokenCount), if (etag == null) headersOf() else headersOf("ETag", etag))

    private fun notModified(): Response<FeedDto> = Response.error(
        "".toResponseBody(),
        okhttp3.Response.Builder()
            .request(Request.Builder().url("https://example.com").build())
            .protocol(Protocol.HTTP_1_1)
            .code(304)
            .message("Not Modified")
            .build(),
    )

    private fun dto(id: Int) =
        TrackDto(id = id, albumId = 2, title = "title", url = "large", thumbnailUrl = "small")

    private fun track(id: Int) =
        Track(id = id, albumId = 2, title = "title", imageUrl = "large", thumbnailUrl = "small")

    private class FakeTrackDao : TrackDao {
        private val albums = MutableStateFlow(emptyList<TrackEntity>())
        private var version: FeedVersionEntity? = null
        var replaceCount = 0
            private set

        override fun observeAll() = albums

        override fun observeById(id: Int) = albums.map { saved -> saved.find { it.id == id } }

        override fun observeByAlbumId(albumId: Int) =
            albums.map { saved -> saved.filter { it.albumId == albumId } }

        override fun observeAlbums() = albums.map { saved ->
            saved.groupBy { it.albumId }.map { (id, tracks) -> AlbumRow(id, tracks.size, tracks.first().thumbnailUrl) }
        }

        override suspend fun insertAll(tracks: List<TrackEntity>) {
            albums.value += tracks
        }

        override suspend fun deleteAll() {
            albums.value = emptyList()
            replaceCount++
        }

        override suspend fun count() = albums.value.size

        override suspend fun feedEtag() = version?.etag

        override suspend fun saveFeedVersion(version: FeedVersionEntity) {
            this.version = version
        }

        override suspend fun deleteFeedVersion() {
            version = null
        }
    }
}
