package fr.leboncoin.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AlbumEntity::class, FavoriteEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class AlbumDatabase : RoomDatabase() {

    abstract fun albumDao(): AlbumDao

    abstract fun favoriteDao(): FavoriteDao
}
