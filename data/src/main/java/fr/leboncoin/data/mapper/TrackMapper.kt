package fr.leboncoin.data.mapper

import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.remote.model.TrackDto
import fr.leboncoin.domain.model.Track

internal fun TrackDto.toEntity() = TrackEntity(
    id = id,
    albumId = albumId,
    title = title,
    imageUrl = url,
    thumbnailUrl = thumbnailUrl,
)

internal fun TrackEntity.toDomain() = Track(
    id = id,
    albumId = albumId,
    title = title,
    imageUrl = imageUrl,
    thumbnailUrl = thumbnailUrl,
)
