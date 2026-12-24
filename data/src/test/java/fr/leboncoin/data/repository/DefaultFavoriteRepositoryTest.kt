package fr.leboncoin.data.repository

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.local.FavoriteDao
import fr.leboncoin.data.local.FavoriteEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DefaultFavoriteRepositoryTest {

    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AlbumDatabase::class.java)
        .build()
    private val repository = DefaultFavoriteRepository(database.favoriteDao())

    @After
    fun tearDown() = database.close()

    @Test
    fun `adds and removes favourites`() = runTest {
        repository.setFavorite(1, isFavorite = true)
        repository.setFavorite(2, isFavorite = true)
        repository.setFavorite(1, isFavorite = false)

        assertEquals(setOf(2), repository.observeFavoriteIds().first())
    }

    @Test
    fun `adding the same favourite twice changes nothing`() = runTest {
        repository.setFavorite(1, isFavorite = true)
        repository.setFavorite(1, isFavorite = true)

        assertEquals(setOf(1), repository.observeFavoriteIds().first())
    }

    @Test
    fun `an album update keeps favourites, even for a missing track`() = runTest {
        repository.setFavorite(1, isFavorite = true)
        repository.setFavorite(2, isFavorite = true)

        database.trackDao().replaceAll(
            listOf(TrackEntity(id = 1, albumId = 1, title = "new", imageUrl = "large", thumbnailUrl = "small")),
            etag = null,
        )

        assertEquals(setOf(1, 2), repository.observeFavoriteIds().first())
    }

    @Test
    fun `lists the favourite tracks in order, and follows both favourites and updates`() = runTest {
        listOf(3, 1, 99).forEach { repository.setFavorite(it, isFavorite = true) }
        database.trackDao().replaceAll(listOf(track(3), track(2), track(1)), etag = null)
        assertEquals(listOf(1, 3), repository.observeFavoriteTracks().first().map { it.id })

        repository.setFavorite(1, isFavorite = false)
        assertEquals(listOf(3), repository.observeFavoriteTracks().first().map { it.id })

        database.trackDao().replaceAll(listOf(track(99, title = "back")), etag = null)
        assertEquals(listOf("back"), repository.observeFavoriteTracks().first().map { it.title })
    }

    private fun track(id: Int, title: String = "title") =
        TrackEntity(id = id, albumId = 1, title = title, imageUrl = "large", thumbnailUrl = "small")

    @Test
    fun `leaving the screen does not interrupt the save`() = runTest {
        val diskReady = CompletableDeferred<Unit>()
        val saved = mutableListOf<Int>()
        val slowDisk = object : FavoriteDao {
            override fun observeIds() = flowOf(emptyList<Int>())
            override fun observeTracks() = flowOf(emptyList<TrackEntity>())
            override suspend fun add(favorite: FavoriteEntity) {
                diskReady.await()
                saved += favorite.id
            }
            override suspend fun remove(id: Int) = Unit
        }
        val save = launch { DefaultFavoriteRepository(slowDisk).setFavorite(1, isFavorite = true) }
        runCurrent()

        save.cancel()
        diskReady.complete(Unit)
        save.join()

        assertEquals(listOf(1), saved)
    }

    @Test
    fun `a favourite that cannot be saved does not crash`() = runTest {
        val fullDisk = object : FavoriteDao {
            override fun observeIds() = flowOf(emptyList<Int>())
            override fun observeTracks() = flowOf(emptyList<TrackEntity>())
            override suspend fun add(favorite: FavoriteEntity) = throw SQLiteFullException()
            override suspend fun remove(id: Int) = throw SQLiteFullException()
        }

        DefaultFavoriteRepository(fullDisk).setFavorite(1, isFavorite = true)
    }
}
