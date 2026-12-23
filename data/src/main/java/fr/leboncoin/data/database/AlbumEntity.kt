package fr.leboncoin.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "albums")
internal data class AlbumEntity(
    @PrimaryKey val id: Int,
    val albumId: Int,
    val title: String,
    val imageUrl: String,
    val thumbnailUrl: String,
)
