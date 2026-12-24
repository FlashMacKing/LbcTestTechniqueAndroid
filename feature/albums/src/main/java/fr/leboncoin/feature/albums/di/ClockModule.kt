package fr.leboncoin.feature.albums.di

import android.os.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
internal object ClockModule {

    /** Kotlin's own [TimeSource.Monotonic] stops while the phone sleeps. This one keeps counting. */
    @Provides
    fun provideTimeSource(): TimeSource = object : AbstractLongTimeSource(DurationUnit.MILLISECONDS) {
        override fun read() = SystemClock.elapsedRealtime()
    }
}
