package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeAlbumRepository : AlbumRepository {
    val saved = MutableStateFlow(
        List(50) { index ->
            Album(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
        }
    )
    var refreshCount = 0
        private set

    override fun observeAlbums() = saved

    override fun observeAlbum(id: Int) = saved.map { albums -> albums.find { it.id == id } }

    override fun observeTracks(albumId: Int) =
        saved.map { albums -> albums.filter { it.albumId == albumId } }

    override suspend fun refreshAlbums(): Result<Int> {
        refreshCount++
        return Result.success(saved.value.size)
    }
}
