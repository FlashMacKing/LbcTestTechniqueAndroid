package fr.leboncoin.data.local

/** The result of grouping the tracks. It has no table of its own. */
internal data class AlbumRow(
    val id: Int,
    val trackCount: Int,
    val coverUrl: String,
)
