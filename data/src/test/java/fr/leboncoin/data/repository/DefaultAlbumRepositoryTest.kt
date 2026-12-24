package fr.leboncoin.data.repository

import fr.leboncoin.data.local.AlbumDao
import fr.leboncoin.data.local.AlbumEntity
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.AlbumDto
import fr.leboncoin.domain.model.Album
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

    private val dao = FakeAlbumDao()

    @Test
    fun `a refresh saves the received albums and returns their count`() = runTest {
        val repository = repository { listOf(dto(7), dto(8)) }

        val result = repository.refreshAlbums()

        assertEquals(Result.success(2), result)
        assertEquals(listOf(album(7), album(8)), repository.observeAlbums().first())
    }

    @Test
    fun `observes one album until an update removes it`() = runTest {
        repository { listOf(dto(7), dto(8)) }.refreshAlbums()
        val repository = repository { listOf(dto(7)) }

        assertEquals(album(8), repository.observeAlbum(8).first())
        repository.refreshAlbums()

        assertEquals(null, repository.observeAlbum(8).first())
    }

    @Test
    fun `observes the tracks of one album`() = runTest {
        val repository = repository { listOf(dto(7), dto(8), dto(9).copy(albumId = 3)) }
        repository.refreshAlbums()

        assertEquals(listOf(album(7), album(8)), repository.observeTracks(albumId = 2).first())
    }

    @Test
    fun `a failed refresh returns the error and keeps the saved albums`() = runTest {
        val error = IOException("offline")
        repository { listOf(dto(1)) }.refreshAlbums()
        val repository = repository { throw error }

        val result = repository.refreshAlbums()

        assertEquals(Result.failure<Int>(error), result)
        assertEquals(listOf(album(1)), repository.observeAlbums().first())
    }

    @Test
    fun `a cancelled refresh stays cancelled`() {
        val repository = repository { throw CancellationException() }

        assertThrows(CancellationException::class.java) {
            runBlocking { repository.refreshAlbums() }
        }
    }

    private fun repository(feed: () -> List<AlbumDto>) = DefaultAlbumRepository(
        albumApiService = object : AlbumApiService {
            override suspend fun getAlbums() = feed()
        },
        albumDao = dao,
    )

    private fun dto(id: Int) =
        AlbumDto(id = id, albumId = 2, title = "title", url = "large", thumbnailUrl = "small")

    private fun album(id: Int) =
        Album(id = id, albumId = 2, title = "title", imageUrl = "large", thumbnailUrl = "small")

    private class FakeAlbumDao : AlbumDao {
        private val albums = MutableStateFlow(emptyList<AlbumEntity>())

        override fun observeAll() = albums

        override fun observeById(id: Int) = albums.map { saved -> saved.find { it.id == id } }

        override fun observeByAlbumId(albumId: Int) =
            albums.map { saved -> saved.filter { it.albumId == albumId } }

        override suspend fun insertAll(albums: List<AlbumEntity>) {
            this.albums.value += albums
        }

        override suspend fun deleteAll() {
            albums.value = emptyList()
        }
    }
}
