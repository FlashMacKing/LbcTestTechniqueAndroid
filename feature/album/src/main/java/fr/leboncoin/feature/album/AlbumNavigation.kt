package fr.leboncoin.feature.album

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.core.ui.isWithinDoubleTap
import fr.leboncoin.domain.model.Track

/** Returns to the album when the user came from it, and opens it otherwise. */
fun NavController.navigateToAlbum(id: Int) {
    if (!popBackStack(AlbumDestination(id), inclusive = false)) navigate(AlbumDestination(id))
}

/** [onBack] returns to the previous screen, which can be a track. [onBackToAlbums] returns to the list. */
fun NavGraphBuilder.albumScreen(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
) {
    composable<AlbumDestination> { entry ->
        val canBeDoubleTap = isWithinDoubleTap()
        AlbumRoute(
            onBack = dropUnlessStarted(block = onBack),
            onBackToAlbums = dropUnlessStarted(block = onBackToAlbums),
            onTrackClick = { track ->
                // Opens one track only, even when two are tapped at the same time.
                if (!canBeDoubleTap && entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    onTrackClick(track)
                }
            },
        )
    }
}
