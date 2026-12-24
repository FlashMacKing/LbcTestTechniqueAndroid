package fr.leboncoin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The ETag of the feed that the saved tracks come from. The table has one row at most.
 *
 * Any change to what the app saves from the feed, including the mapping, must empty this table in a
 * migration. Otherwise the server keeps answering that nothing changed, and the old rows stay.
 */
@Entity(tableName = "feed_version")
internal data class FeedVersionEntity(
    val etag: String,
    @PrimaryKey val id: Int = 0,
)
