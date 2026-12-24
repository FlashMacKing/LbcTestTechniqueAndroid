package fr.leboncoin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal interface TrackDao {

    @Query("SELECT * FROM albums ORDER BY id")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM albums WHERE id = :id")
    fun observeById(id: Int): Flow<TrackEntity?>

    @Query("SELECT * FROM albums WHERE albumId = :albumId ORDER BY id")
    fun observeByAlbumId(albumId: Int): Flow<List<TrackEntity>>

    @Insert
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM albums")
    suspend fun deleteAll()

    /** Observers never see the table half replaced, and a failure keeps the previous rows. */
    @Transaction
    suspend fun replaceAll(tracks: List<TrackEntity>) {
        deleteAll()
        insertAll(tracks)
    }
}
