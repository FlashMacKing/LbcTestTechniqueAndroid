package fr.leboncoin.data.mapper

import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album

internal fun AlbumDto.toDomain() = Album(
    id = id,
    albumId = albumId,
    title = title,
    imageUrl = url,
    thumbnailUrl = thumbnailUrl,
)
