package fr.leboncoin.feature.detail

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.domain.model.Album

fun NavController.navigateToAlbumDetail(id: Int) = navigate(AlbumDetailDestination(id))

fun NavGraphBuilder.albumDetailScreen(onBack: () -> Unit, onTrackClick: (Album) -> Unit) {
    composable<AlbumDetailDestination> { entry ->
        // A second tap during the closing animation would also close the list. Not dropUnlessResumed:
        // it would ignore taps until the opening animation ends.
        AlbumDetailRoute(
            onBack = dropUnlessStarted(block = onBack),
            onTrackClick = { track ->
                // Resumed once the opening animation ends. Until then, the second tap of a double tap
                // would open the track that has just appeared under the finger.
                if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) onTrackClick(track)
            },
        )
    }
}
