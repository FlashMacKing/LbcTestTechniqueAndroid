package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import fr.leboncoin.domain.model.Track
import fr.leboncoin.feature.album.albumScreen
import fr.leboncoin.feature.album.navigateToAlbum
import fr.leboncoin.feature.albums.AlbumsDestination
import fr.leboncoin.feature.albums.albumsScreen
import fr.leboncoin.feature.detail.navigateToTrackDetail
import fr.leboncoin.feature.detail.trackDetailScreen

/** Connects the features, which do not know about each other. */
@Composable
internal fun AppNavHost(
    onAlbumOpened: () -> Unit,
    onTrackOpened: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val openAlbum: (Int) -> Unit = { albumId ->
        onAlbumOpened()
        navController.navigateToAlbum(albumId)
    }
    val openTrack: (Track) -> Unit = { track ->
        onTrackOpened(track)
        navController.navigateToTrackDetail(track.id)
    }
    val backToAlbums: () -> Unit = { navController.popBackStack<AlbumsDestination>(inclusive = false) }
    NavHost(navController = navController, startDestination = AlbumsDestination, modifier = modifier) {
        albumsScreen(onAlbumClick = { openAlbum(it.id) }, onTrackClick = openTrack)
        albumScreen(
            onBack = navController::popBackStack,
            onBackToAlbums = backToAlbums,
            onTrackClick = openTrack,
        )
        trackDetailScreen(
            onBack = navController::popBackStack,
            onBackToAlbums = backToAlbums,
            onTrackClick = openTrack,
            onAlbumClick = openAlbum,
        )
    }
}
