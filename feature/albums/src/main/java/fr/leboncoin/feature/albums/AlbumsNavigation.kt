package fr.leboncoin.feature.albums

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import kotlinx.serialization.Serializable

@Serializable
data object AlbumsDestination

fun NavGraphBuilder.albumsScreen(onAlbumClick: (Album) -> Unit, onTrackClick: (Track) -> Unit) {
    composable<AlbumsDestination> { entry ->
        // Opens one screen only, even when two items are tapped at the same time.
        fun isOpen() = entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        AlbumsRoute(
            onAlbumClick = { if (isOpen()) onAlbumClick(it) },
            onTrackClick = { if (isOpen()) onTrackClick(it) },
        )
    }
}
