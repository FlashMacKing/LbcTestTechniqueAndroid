package fr.leboncoin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One track. The table keeps the name it had when a track was called an album, so saved data stays valid. */
@Entity(tableName = "albums")
internal data class TrackEntity(
    @PrimaryKey val id: Int,
    val albumId: Int,
    val title: String,
    val imageUrl: String,
    val thumbnailUrl: String,
)
