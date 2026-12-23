package fr.leboncoin.data.repository

import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import javax.inject.Inject

internal class DefaultAlbumRepository @Inject constructor(
    private val albumApiService: AlbumApiService,
) : AlbumRepository {

    override suspend fun getAlbums(): List<Album> =
        albumApiService.getAlbums().map { it.toDomain() }
}
