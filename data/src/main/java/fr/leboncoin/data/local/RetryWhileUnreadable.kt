package fr.leboncoin.data.local

import android.database.sqlite.SQLiteException
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen

private const val TAG = "AlbumDatabase"
private const val FIRST_RETRY_MILLIS = 2_000L
private const val LAST_RETRY_MILLIS = 16_000L

/**
 * Reads again later when the database cannot be read, for example because its file cannot be opened.
 * The error would otherwise close the app, at each start.
 *
 * What was already read stays on the screen. [onNeverRead] can emit a value when nothing was.
 */
internal fun <T> Flow<T>.retryWhileUnreadable(
    onNeverRead: suspend FlowCollector<T>.() -> Unit = {},
): Flow<T> {
    val source = this
    return flow {
        var wasRead = false
        var retryMillis = FIRST_RETRY_MILLIS
        emitAll(
            source
                .onEach {
                    wasRead = true
                    retryMillis = FIRST_RETRY_MILLIS
                }
                .retryWhen { cause, _ ->
                    if (cause !is SQLiteException) return@retryWhen false
                    // Once per failure, not once per attempt.
                    if (retryMillis == FIRST_RETRY_MILLIS) Log.w(TAG, "The database could not be read", cause)
                    if (!wasRead) onNeverRead()
                    delay(retryMillis)
                    retryMillis = (retryMillis * 2).coerceAtMost(LAST_RETRY_MILLIS)
                    true
                }
        )
    }
}
