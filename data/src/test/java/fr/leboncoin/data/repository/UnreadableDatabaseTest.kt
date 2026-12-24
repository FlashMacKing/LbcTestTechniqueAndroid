package fr.leboncoin.data.repository

import android.content.Context
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDiskIOException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.FavoriteDao
import fr.leboncoin.data.local.FavoriteEntity
import fr.leboncoin.data.local.TrackDao
import fr.leboncoin.data.local.TrackEntity
import fr.leboncoin.data.local.retryWhileUnreadable
import fr.leboncoin.data.remote.api.AlbumApiService
import fr.leboncoin.data.remote.model.FeedDto
import fr.leboncoin.domain.model.Album
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.toList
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

    private val api = object : AlbumApiService {
        override suspend fun getTracks(etag: String?) = Response.success(FeedDto(emptyList()))
    }
    private val albums = DefaultAlbumRepository(api, database.trackDao())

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

    @Test
    fun `every other read is tried again too`() = runTest {
        assertTrue(file.delete())
        database.trackDao().replaceAll(listOf(track), etag = null)
        database.favoriteDao().add(FavoriteEntity(7))
        val trackDao = database.trackDao()
        val favoriteDao = database.favoriteDao()
        val albums = DefaultAlbumRepository(
            albumApiService = api,
            trackDao = object : TrackDao by trackDao {
                override fun observeAll() = trackDao.observeAll().failingOnce()
                override fun observeById(id: Int) = trackDao.observeById(id).failingOnce()
                override fun observeByAlbumId(albumId: Int) = trackDao.observeByAlbumId(albumId).failingOnce()
            },
        )
        val favorites = DefaultFavoriteRepository(
            object : FavoriteDao by favoriteDao {
                override fun observeIds() = favoriteDao.observeIds().failingOnce()
                override fun observeTracks() = favoriteDao.observeTracks().failingOnce()
            }
        )

        assertEquals(listOf(7), albums.observeTracks().first().map { it.id })
        assertEquals(listOf(7), albums.observeTracks(albumId = 1).first().map { it.id })
        assertEquals(7, albums.observeTrack(7).first()?.id)
        assertEquals(setOf(7), favorites.observeFavoriteIds().first())
        assertEquals(listOf(7), favorites.observeFavoriteTracks().first().map { it.id })
    }

    @Test
    fun `an error after a read keeps what was read, and does not replace it with nothing`() = runTest {
        var reads = 0
        val source = flow {
            reads++
            emit("read $reads")
            if (reads == 1) throw SQLiteDiskIOException()
        }

        assertEquals(listOf("read 1", "read 2"), source.retryWhileUnreadable { emit("nothing") }.toList())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `waits longer after each failure, up to 16 seconds`() = runTest {
        val attempts = mutableListOf<Long>()
        val source = flow<Int> {
            attempts += testScheduler.currentTime / 1_000
            throw SQLiteDiskIOException()
        }

        withTimeoutOrNull(63_000) { source.retryWhileUnreadable().collect() }

        assertEquals(listOf<Long>(0, 2, 6, 14, 30, 46, 62), attempts)
    }

    @Test
    fun `other errors are not hidden`() {
        val broken = flow<Int> { throw IllegalStateException() }.retryWhileUnreadable()

        assertThrows(IllegalStateException::class.java) { runBlocking { broken.first() } }
    }

    private fun <T> Flow<T>.failingOnce(): Flow<T> {
        var hasFailed = false
        return onStart {
            if (!hasFailed) {
                hasFailed = true
                throw SQLiteCantOpenDatabaseException()
            }
        }
    }

    private suspend fun repair() {
        if (file.delete()) database.trackDao().replaceAll(listOf(track), etag = null)
    }
}
