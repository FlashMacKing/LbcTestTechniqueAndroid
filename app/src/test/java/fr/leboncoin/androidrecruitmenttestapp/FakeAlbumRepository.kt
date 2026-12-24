package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeAlbumRepository : AlbumRepository {
    val saved = MutableStateFlow(
        List(50) { index ->
            Track(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
        }
    )
    var refreshCount = 0
        private set

    override fun observeAlbums() = throw NotImplementedError("Not used yet")

    override fun observeTracks() = saved

    override fun observeTrack(id: Int) = saved.map { tracks -> tracks.find { it.id == id } }

    override fun observeTracks(albumId: Int) =
        saved.map { tracks -> tracks.filter { it.albumId == albumId } }

    override suspend fun refreshAlbums(): Result<Int> {
        refreshCount++
        return Result.success(saved.value.size)
    }
}
