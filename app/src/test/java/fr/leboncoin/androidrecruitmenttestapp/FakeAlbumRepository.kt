package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.flowOf

internal class FakeAlbumRepository : AlbumRepository {
    private val albums = List(50) { index ->
        Album(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
    }
    var refreshCount = 0
        private set

    override fun observeAlbums() = flowOf(albums)

    override fun observeAlbum(id: Int) = flowOf(albums.find { it.id == id })

    override fun observeTracks(albumId: Int) = flowOf(albums.filter { it.albumId == albumId })

    override suspend fun refreshAlbums(): Result<Int> {
        refreshCount++
        return Result.success(albums.size)
    }
}
