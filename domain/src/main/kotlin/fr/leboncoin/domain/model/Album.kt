package fr.leboncoin.domain.model

/** A group of tracks. The feed gives no name and no cover, so [coverUrl] is the image of the first track. */
data class Album(
    val id: Int,
    val trackCount: Int,
    val coverUrl: String,
)
