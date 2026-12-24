package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import fr.leboncoin.domain.model.Track
import fr.leboncoin.feature.albums.AlbumsDestination
import fr.leboncoin.feature.albums.albumsScreen
import fr.leboncoin.feature.detail.trackDetailScreen
import fr.leboncoin.feature.detail.navigateToTrackDetail

/** Connects the features, which do not know about each other. */
@Composable
internal fun AppNavHost(onAlbumOpened: (Track) -> Unit, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val openAlbum: (Track) -> Unit = { album ->
        onAlbumOpened(album)
        navController.navigateToTrackDetail(album.id)
    }

    NavHost(navController = navController, startDestination = AlbumsDestination, modifier = modifier) {
        albumsScreen(onAlbumClick = openAlbum)
        trackDetailScreen(
            onBack = navController::popBackStack,
            onBackToAlbums = { navController.popBackStack<AlbumsDestination>(inclusive = false) },
            onTrackClick = openAlbum,
        )
    }
}
