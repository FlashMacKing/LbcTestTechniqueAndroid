package fr.leboncoin.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlbumDaoTest {

    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AlbumDatabase::class.java)
        .build()
    private val dao = database.albumDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `is empty before the first save`() = runTest {
        assertEquals(emptyList<AlbumEntity>(), dao.observeAll().first())
    }

    @Test
    fun `returns saved albums ordered by id`() = runTest {
        dao.replaceAll(listOf(album(2), album(1)))

        assertEquals(listOf(album(1), album(2)), dao.observeAll().first())
    }

    @Test
    fun `replaces changed albums and removes missing ones`() = runTest {
        dao.replaceAll(listOf(album(1), album(2)))

        dao.replaceAll(listOf(album(2, title = "new")))

        assertEquals(listOf(album(2, title = "new")), dao.observeAll().first())
    }

    @Test
    fun `keeps the previous albums when a replacement fails`() = runTest {
        dao.replaceAll(listOf(album(1)))

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { dao.replaceAll(listOf(album(2), album(2))) }
        }

        assertEquals(listOf(album(1)), dao.observeAll().first())
    }

    @Test
    fun `finds one album by its id`() = runTest {
        dao.replaceAll(listOf(album(1), album(2)))

        assertEquals(album(2), dao.observeById(2).first())
        assertEquals(null, dao.observeById(3).first())
    }

    @Test
    fun `finds the tracks of one album, ordered by id`() = runTest {
        dao.replaceAll(listOf(album(3), album(2).copy(albumId = 2), album(1)))

        assertEquals(listOf(album(1), album(3)), dao.observeByAlbumId(1).first())
        assertEquals(emptyList<AlbumEntity>(), dao.observeByAlbumId(3).first())
    }

    private fun album(id: Int, title: String = "title") =
        AlbumEntity(id = id, albumId = 1, title = title, imageUrl = "large", thumbnailUrl = "small")
}
