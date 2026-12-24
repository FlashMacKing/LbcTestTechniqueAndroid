package fr.leboncoin.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlbumDatabaseMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `keeps saved albums when favourites are added`() = runTest {
        createVersion1()

        val database = Room.databaseBuilder(context, AlbumDatabase::class.java, NAME).build()
        database.favoriteDao().add(FavoriteEntity(7))

        val album = TrackEntity(id = 7, albumId = 1, title = "title", imageUrl = "large", thumbnailUrl = "small")
        assertEquals(listOf(album), database.trackDao().observeAll().first())
        assertEquals(listOf(7), database.favoriteDao().observeIds().first())
        database.close()
    }

    @Test
    fun `keeps tracks and favourites when the feed version is added, and asks for the whole feed once`() = runTest {
        createVersion1()
        context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use {
            it.execSQL("CREATE TABLE `favorites` (`id` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            it.execSQL("INSERT INTO favorites VALUES (7)")
            it.version = 2
        }

        val database = Room.databaseBuilder(context, AlbumDatabase::class.java, NAME).build()

        assertEquals(listOf(7), database.favoriteDao().observeTracks().first().map { it.id })
        assertEquals(null, database.trackDao().feedEtag())
        database.close()
    }

    /** The table as described in data/schemas, version 1. */
    private fun createVersion1() = context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use {
        it.execSQL(
            "CREATE TABLE `albums` (`id` INTEGER NOT NULL, `albumId` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                "`imageUrl` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        it.execSQL("INSERT INTO albums VALUES (7, 1, 'title', 'large', 'small')")
        it.version = 1
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
