package fr.leboncoin.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.leboncoin.data.repository.DefaultAlbumRepository
import fr.leboncoin.data.repository.DefaultFavoriteRepository
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import javax.inject.Singleton

/** Public so that tests of the whole app can replace the repositories. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    internal abstract fun bindAlbumRepository(repository: DefaultAlbumRepository): AlbumRepository

    @Binds
    @Singleton
    internal abstract fun bindFavoriteRepository(repository: DefaultFavoriteRepository): FavoriteRepository
}
