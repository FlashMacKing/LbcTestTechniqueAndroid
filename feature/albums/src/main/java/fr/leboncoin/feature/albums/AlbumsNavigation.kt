package fr.leboncoin.feature.albums

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.leboncoin.domain.model.Album
import kotlinx.serialization.Serializable

@Serializable
data object AlbumsDestination

fun NavGraphBuilder.albumsScreen(onAlbumClick: (Album) -> Unit) {
    composable<AlbumsDestination> { AlbumsRoute(onAlbumClick = onAlbumClick) }
}
