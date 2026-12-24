package fr.leboncoin.feature.albums.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

/** Where the list is filtered. Injected, so that tests can control it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FilterDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {

    @Provides
    @FilterDispatcher
    fun provideFilterDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
