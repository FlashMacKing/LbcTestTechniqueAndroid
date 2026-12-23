package fr.leboncoin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Has no foreign key to the albums: a favourite must survive when an update replaces them. */
@Entity(tableName = "favorites")
internal data class FavoriteEntity(@PrimaryKey val id: Int)
