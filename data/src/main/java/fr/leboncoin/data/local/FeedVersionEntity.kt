package fr.leboncoin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The ETag of the feed that the saved tracks come from. The table has one row at most.
 *
 * A migration that needs more data from the feed must empty this table. Otherwise the server keeps
 * answering that nothing changed, and the new data never arrives.
 */
@Entity(tableName = "feed_version")
internal data class FeedVersionEntity(
    val etag: String,
    @PrimaryKey val id: Int = 0,
)
