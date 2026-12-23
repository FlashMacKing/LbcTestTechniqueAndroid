package fr.leboncoin.domain.model

data class Album(
    val id: Int,
    val albumId: Int,
    val title: String,
    val imageUrl: String,
    val thumbnailUrl: String,
)
