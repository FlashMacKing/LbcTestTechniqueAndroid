package fr.leboncoin.data.repository

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.AlbumEntity
import fr.leboncoin.data.local.FavoriteDao
import fr.leboncoin.data.local.FavoriteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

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
    fun `an album update keeps favourites, even for a missing album`() = runTest {
        repository.setFavorite(1, isFavorite = true)
        repository.setFavorite(2, isFavorite = true)

        database.albumDao().replaceAll(
            listOf(AlbumEntity(id = 1, albumId = 1, title = "new", imageUrl = "large", thumbnailUrl = "small"))
        )

        assertEquals(setOf(1, 2), repository.observeFavoriteIds().first())
    }

    @Test
    fun `a favourite that cannot be saved does not crash`() = runTest {
        val fullDisk = object : FavoriteDao {
            override fun observeIds() = flowOf(emptyList<Int>())
            override suspend fun add(favorite: FavoriteEntity) = throw SQLiteFullException()
            override suspend fun remove(id: Int) = throw SQLiteFullException()
        }

        DefaultFavoriteRepository(fullDisk).setFavorite(1, isFavorite = true)
    }
}
