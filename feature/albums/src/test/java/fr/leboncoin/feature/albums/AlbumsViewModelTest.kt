package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class AlbumsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `exposes the albums returned by the repository`() {
        val album = Album(id = 1, albumId = 1, title = "t", imageUrl = "u", thumbnailUrl = "tu")

        val viewModel = AlbumsViewModel(FakeAlbumRepository { listOf(album) })

        assertEquals(listOf(album), viewModel.albums.value)
    }

    @Test
    fun `keeps an empty list when loading fails`() {
        val viewModel = AlbumsViewModel(FakeAlbumRepository { throw IOException("offline") })

        assertEquals(emptyList<Album>(), viewModel.albums.value)
    }

    private class FakeAlbumRepository(private val load: () -> List<Album>) : AlbumRepository {
        override suspend fun getAlbums(): List<Album> = load()
    }
}
