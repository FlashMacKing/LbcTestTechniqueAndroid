package fr.leboncoin.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class, FavoriteEntity::class, FeedVersionEntity::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
internal abstract class AlbumDatabase : RoomDatabase() {

    abstract fun trackDao(): TrackDao

    abstract fun favoriteDao(): FavoriteDao
}
