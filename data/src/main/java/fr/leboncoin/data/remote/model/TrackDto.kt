package fr.leboncoin.data.remote.model

import kotlinx.serialization.Serializable

/** A missing image is accepted, because the screens have a placeholder. */
@Serializable
internal data class TrackDto(
    val id: Int,
    val albumId: Int,
    val title: String,
    val url: String = "",
    val thumbnailUrl: String = "",
)
