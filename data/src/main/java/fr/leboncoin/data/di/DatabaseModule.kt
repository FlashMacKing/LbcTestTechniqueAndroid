package fr.leboncoin.data.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.leboncoin.data.local.AlbumDao
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.FavoriteDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AlbumDatabase =
        Room.databaseBuilder(context, AlbumDatabase::class.java, "albums.db").build()

    @Provides
    fun provideAlbumDao(database: AlbumDatabase): AlbumDao = database.albumDao()

    @Provides
    fun provideFavoriteDao(database: AlbumDatabase): FavoriteDao = database.favoriteDao()
}
