package fr.leboncoin.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
internal data class TrackDto(
    val id: Int,
    val albumId: Int,
    val title: String,
    val url: String,
    val thumbnailUrl: String,
)
