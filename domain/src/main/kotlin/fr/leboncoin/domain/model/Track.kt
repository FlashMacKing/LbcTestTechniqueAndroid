package fr.leboncoin.domain.model

/** One item of the feed. Every item belongs to an album. */
data class Track(
    val id: Int,
    val albumId: Int,
    val title: String,
    val imageUrl: String,
    val thumbnailUrl: String,
)
