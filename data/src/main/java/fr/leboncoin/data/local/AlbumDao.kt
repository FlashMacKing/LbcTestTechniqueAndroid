package fr.leboncoin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal interface AlbumDao {

    @Query("SELECT * FROM albums ORDER BY id")
    fun observeAll(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE id = :id")
    fun observeById(id: Int): Flow<AlbumEntity?>

    @Query("SELECT * FROM albums WHERE albumId = :albumId ORDER BY id")
    fun observeByAlbumId(albumId: Int): Flow<List<AlbumEntity>>

    @Insert
    suspend fun insertAll(albums: List<AlbumEntity>)

    @Query("DELETE FROM albums")
    suspend fun deleteAll()

    /** Observers never see the table half replaced, and a failure keeps the previous rows. */
    @Transaction
    suspend fun replaceAll(albums: List<AlbumEntity>) {
        deleteAll()
        insertAll(albums)
    }
}
