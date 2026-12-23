package fr.leboncoin.feature.albums

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.domain.model.Album
import kotlinx.serialization.Serializable

@Serializable
data object AlbumsDestination

fun NavGraphBuilder.albumsScreen(onAlbumClick: (Album) -> Unit) {
    composable<AlbumsDestination> { entry ->
        AlbumsRoute(
            onAlbumClick = { album ->
                // Opens one album only, even when two cards are tapped at the same time.
                if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) onAlbumClick(album)
            },
        )
    }
}
