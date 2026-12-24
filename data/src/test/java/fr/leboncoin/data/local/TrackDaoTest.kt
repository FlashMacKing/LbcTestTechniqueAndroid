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
class TrackDaoTest {

    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AlbumDatabase::class.java)
        .build()
    private val dao = database.trackDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `is empty before the first save`() = runTest {
        assertEquals(emptyList<TrackEntity>(), dao.observeAll().first())
    }

    @Test
    fun `returns saved tracks ordered by id`() = runTest {
        dao.replaceAll(listOf(track(2), track(1)))

        assertEquals(listOf(track(1), track(2)), dao.observeAll().first())
    }

    @Test
    fun `replaces changed tracks and removes missing ones`() = runTest {
        dao.replaceAll(listOf(track(1), track(2)))

        dao.replaceAll(listOf(track(2, title = "new")))

        assertEquals(listOf(track(2, title = "new")), dao.observeAll().first())
    }

    @Test
    fun `keeps the previous tracks when a replacement fails`() = runTest {
        dao.replaceAll(listOf(track(1)))

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { dao.replaceAll(listOf(track(2), track(2))) }
        }

        assertEquals(listOf(track(1)), dao.observeAll().first())
    }

    @Test
    fun `finds one track by its id`() = runTest {
        dao.replaceAll(listOf(track(1), track(2)))

        assertEquals(track(2), dao.observeById(2).first())
        assertEquals(null, dao.observeById(3).first())
    }

    @Test
    fun `finds the tracks of one album, ordered by id`() = runTest {
        dao.replaceAll(listOf(track(3), track(2).copy(albumId = 2), track(1)))

        assertEquals(listOf(track(1), track(3)), dao.observeByAlbumId(1).first())
        assertEquals(emptyList<TrackEntity>(), dao.observeByAlbumId(3).first())
    }

    @Test
    fun `groups the tracks into albums, with the image of the first track`() = runTest {
        dao.replaceAll(
            listOf(
                track(12).copy(albumId = 2, thumbnailUrl = "twelve"),
                track(3).copy(thumbnailUrl = "three"),
                track(10).copy(albumId = 2, thumbnailUrl = "ten"),
                track(1).copy(thumbnailUrl = "one"),
                track(11).copy(albumId = 2, thumbnailUrl = "eleven"),
            )
        )

        assertEquals(
            listOf(
                AlbumRow(id = 1, trackCount = 2, coverUrl = "one"),
                AlbumRow(id = 2, trackCount = 3, coverUrl = "ten"),
            ),
            dao.observeAlbums().first(),
        )
    }

    @Test
    fun `keeps the etag of the feed that the saved tracks come from`() = runTest {
        assertEquals(null, dao.feedEtag())

        dao.replaceAll(listOf(track(1)), etag = "first")
        assertEquals("first", dao.feedEtag())
        dao.replaceAll(listOf(track(1), track(2)), etag = "second")
        assertEquals("second", dao.feedEtag())
        assertEquals(2, dao.count())

        dao.replaceAll(listOf(track(1)), etag = null)
        assertEquals(null, dao.feedEtag())
    }

    @Test
    fun `a failed replacement keeps the previous etag too`() = runTest {
        dao.replaceAll(listOf(track(1)), etag = "first")

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { dao.replaceAll(listOf(track(2), track(2)), etag = "second") }
        }

        assertEquals("first", dao.feedEtag())
    }

    @Test
    fun `has no etag when no track is saved, so the whole feed is asked for`() = runTest {
        dao.replaceAll(emptyList(), etag = "empty feed")

        assertEquals(null, dao.feedEtag())
    }

    /** For the tests where the version of the feed does not matter. */
    private suspend fun TrackDao.replaceAll(tracks: List<TrackEntity>) = replaceAll(tracks, etag = null)

    private fun track(id: Int, title: String = "title") =
        TrackEntity(id = id, albumId = 1, title = title, imageUrl = "large", thumbnailUrl = "small")
}
