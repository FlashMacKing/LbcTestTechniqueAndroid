package fr.leboncoin.androidrecruitmenttestapp

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** 100 albums of 50 tracks, like the feed. */
internal class FakeAlbumRepository : AlbumRepository {
    val saved = MutableStateFlow(
        List(5_000) { index ->
            Track(
                id = index + 1,
                albumId = index / 50 + 1,
                title = "title ${index + 1}",
                imageUrl = "",
                thumbnailUrl = "",
            )
        }
    )
    var refreshCount = 0
        private set

    override fun observeAlbums() = saved.map { tracks ->
        tracks.groupBy(Track::albumId).map { (id, tracks) -> Album(id, tracks.size, tracks.first().thumbnailUrl) }
    }

    override fun observeTracks() = saved

    override fun observeTracks(albumId: Int) = saved.map { tracks -> tracks.filter { it.albumId == albumId } }

    override fun observeTrack(id: Int) = saved.map { tracks -> tracks.find { it.id == id } }

    override suspend fun refreshAlbums(): Result<Int> {
        refreshCount++
        return Result.success(saved.value.size)
    }
}
