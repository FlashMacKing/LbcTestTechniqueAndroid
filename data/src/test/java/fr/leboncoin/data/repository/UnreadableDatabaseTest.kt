package fr.leboncoin.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.local.retryWhileUnreadable
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.TrackDto
import fr.leboncoin.domain.model.Album
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response

/** On a real database whose file cannot be opened, because a folder has its name. */
@RunWith(AndroidJUnit4::class)
class UnreadableDatabaseTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = context.getDatabasePath("unreadable.db")
    private val database = Room.databaseBuilder(context, AlbumDatabase::class.java, file.name).build()
    private val track = TrackEntity(id = 7, albumId = 1, title = "title", imageUrl = "large", thumbnailUrl = "small")

    private val albums = DefaultAlbumRepository(
        albumApiService = object : AlbumApiService {
            override suspend fun getTracks(etag: String?) = Response.success(emptyList<TrackDto>())
        },
        trackDao = database.trackDao(),
    )
    private val favorites = DefaultFavoriteRepository(database.favoriteDao())

    @Before
    fun setUp() = assertTrue(file.mkdirs())

    @After
    fun tearDown() = database.close()

    @Test
    fun `the albums look unsaved and the update fails, so the screen can show its error`() = runTest {
        assertEquals(emptyList<Album>(), albums.observeAlbums().first())
        assertTrue(albums.refreshAlbums().isFailure)
    }

    @Test
    fun `the albums appear by themselves once the database can be read`() = runTest {
        val shown = albums.observeAlbums()
            .onEach { if (it.isEmpty()) repair() }
            .first { it.isNotEmpty() }

        assertEquals(listOf(Album(id = 1, trackCount = 1, coverUrl = "small")), shown)
    }

    /** In real time, because the database fails on its own thread. */
    @Test
    fun `the other screens wait instead of closing the app`(): Unit = runBlocking {
        listOf(
            albums.observeTracks(),
            albums.observeTracks(albumId = 1),
            albums.observeTrack(7),
            favorites.observeFavoriteIds(),
            favorites.observeFavoriteTracks(),
        ).forEach { flow ->
            assertEquals("nothing", withTimeoutOrNull(300) { flow.first() } ?: "nothing")
        }
    }

    @Test
    fun `other errors are not hidden`() {
        val broken = flow<Int> { throw IllegalStateException() }.retryWhileUnreadable()

        assertThrows(IllegalStateException::class.java) { runBlocking { broken.first() } }
    }

    private suspend fun repair() {
        if (file.delete()) database.trackDao().replaceAll(listOf(track), etag = null)
    }
}
