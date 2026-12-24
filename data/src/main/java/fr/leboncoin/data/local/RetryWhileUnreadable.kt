package fr.leboncoin.data.local

import android.database.sqlite.SQLiteException
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.retryWhen

private const val TAG = "AlbumDatabase"
private const val RETRY_MILLIS = 2_000L

/**
 * Reads again later when the database cannot be read, for example because its file cannot be opened.
 * The error would otherwise close the app, at each start. [onUnreadable] can emit a value meanwhile.
 */
internal fun <T> Flow<T>.retryWhileUnreadable(
    onUnreadable: suspend FlowCollector<T>.() -> Unit = {},
): Flow<T> = retryWhen { cause, _ ->
    if (cause !is SQLiteException) return@retryWhen false
    Log.w(TAG, "The database could not be read", cause)
    onUnreadable()
    delay(RETRY_MILLIS)
    true
}
