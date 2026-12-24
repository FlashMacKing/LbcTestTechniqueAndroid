package fr.leboncoin.feature.detail

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.core.ui.isWithinDoubleTap
import fr.leboncoin.domain.model.Track

fun NavController.navigateToTrackDetail(id: Int) = navigate(TrackDetailDestination(id))

/** [onBack] returns to the previous screen, which can be another track. [onBackToAlbums] returns to the list. */
fun NavGraphBuilder.trackDetailScreen(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onAlbumClick: (albumId: Int) -> Unit,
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
            onAlbumClick = { albumId ->
                if (!canBeDoubleTap && entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    onAlbumClick(albumId)
                }
            },
        )
    }
}
