package fr.leboncoin.data.repository

import fr.leboncoin.data.local.AlbumRow
import fr.leboncoin.data.local.TrackDao
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.TrackDto
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class DefaultAlbumRepositoryTest {

    private val dao = FakeTrackDao()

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

    private fun repository(feed: () -> List<TrackDto>) = DefaultAlbumRepository(
        albumApiService = object : AlbumApiService {
            override suspend fun getAlbums() = feed()
        },
        trackDao = dao,
    )

    private fun dto(id: Int) =
        TrackDto(id = id, albumId = 2, title = "title", url = "large", thumbnailUrl = "small")

    private fun track(id: Int) =
        Track(id = id, albumId = 2, title = "title", imageUrl = "large", thumbnailUrl = "small")

    private class FakeTrackDao : TrackDao {
        private val albums = MutableStateFlow(emptyList<TrackEntity>())

        override fun observeAll() = albums

        override fun observeById(id: Int) = albums.map { saved -> saved.find { it.id == id } }

        override fun observeByAlbumId(albumId: Int) =
            albums.map { saved -> saved.filter { it.albumId == albumId } }

        override fun observeAlbums() = albums.map { saved ->
            saved.groupBy { it.albumId }.map { (id, tracks) -> AlbumRow(id, tracks.size, tracks.first().thumbnailUrl) }
        }

        override suspend fun insertAll(albums: List<TrackEntity>) {
            this.albums.value += albums
        }

        override suspend fun deleteAll() {
            albums.value = emptyList()
        }
    }
}
