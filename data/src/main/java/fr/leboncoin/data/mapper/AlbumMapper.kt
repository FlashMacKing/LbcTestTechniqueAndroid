package fr.leboncoin.data.mapper

import fr.leboncoin.data.database.AlbumEntity
import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album

internal fun AlbumDto.toEntity() = AlbumEntity(
    id = id,
    albumId = albumId,
    title = title,
    imageUrl = url,
    thumbnailUrl = thumbnailUrl,
)

internal fun AlbumEntity.toDomain() = Album(
    id = id,
    albumId = albumId,
    title = title,
    imageUrl = imageUrl,
    thumbnailUrl = thumbnailUrl,
)
