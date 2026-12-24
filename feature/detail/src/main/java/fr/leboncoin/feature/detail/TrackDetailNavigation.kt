package fr.leboncoin.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.delay

fun NavController.navigateToTrackDetail(id: Int) = navigate(TrackDetailDestination(id))

/** [onBack] returns to the previous screen, which can be another track. [onBackToAlbums] returns to the list. */
fun NavGraphBuilder.trackDetailScreen(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
) {
    composable<TrackDetailDestination> { entry ->
        val canBeDoubleTap = isWithinDoubleTap()
        // A second tap during the closing animation would also close the list. Not dropUnlessResumed:
        // it would ignore taps until the opening animation ends.
        TrackDetailRoute(
            onBack = dropUnlessStarted(block = onBack),
            onBackToAlbums = dropUnlessStarted(block = onBackToAlbums),
            onTrackClick = { track ->
                if (!canBeDoubleTap && entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    onTrackClick(track)
                }
            },
        )
    }
}

/**
 * True for a short time after the screen appears. The second tap of a double tap would otherwise open
 * the track that has just appeared under the finger.
 */
@Composable
private fun isWithinDoubleTap(): Boolean {
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var isWithin by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(timeout)
        isWithin = false
    }
    return isWithin
}
