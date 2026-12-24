package fr.leboncoin.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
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

    // With one MIN(), SQLite takes the other columns from the row that holds the smallest value.
    @Query(
        """
        SELECT albumId AS id, trackCount, thumbnailUrl AS coverUrl
        FROM (SELECT albumId, thumbnailUrl, COUNT(*) AS trackCount, MIN(id) FROM albums GROUP BY albumId)
        ORDER BY albumId
        """
    )
    fun observeAlbums(): Flow<List<AlbumRow>>

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun count(): Int

    /** Null when no track is saved, because the app then needs the whole feed. */
    @Query("SELECT etag FROM feed_version WHERE EXISTS (SELECT 1 FROM albums)")
    suspend fun feedEtag(): String?

    @Insert
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Query("DELETE FROM albums")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFeedVersion(version: FeedVersionEntity)

    @Query("DELETE FROM feed_version")
    suspend fun deleteFeedVersion()

    /**
     * Observers never see the table half replaced, and a failure keeps the previous rows. [etag] is saved
     * with the tracks, so it never describes a feed that the app does not have.
     */
    @Transaction
    suspend fun replaceAll(tracks: List<TrackEntity>, etag: String?) {
        deleteAll()
        insertAll(tracks)
        if (etag == null) deleteFeedVersion() else saveFeedVersion(FeedVersionEntity(etag))
    }
}
