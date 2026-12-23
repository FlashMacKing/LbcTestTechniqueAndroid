package fr.leboncoin.data.repository

import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultAlbumRepositoryTest {

    @Test
    fun `maps network albums to domain albums`() = runTest {
        val service = object : AlbumApiService {
            override suspend fun getAlbums() = listOf(
                AlbumDto(id = 7, albumId = 2, title = "title", url = "large", thumbnailUrl = "small")
            )
        }

        val albums = DefaultAlbumRepository(service).getAlbums()

        assertEquals(
            listOf(Album(id = 7, albumId = 2, title = "title", imageUrl = "large", thumbnailUrl = "small")),
            albums,
        )
    }
}
