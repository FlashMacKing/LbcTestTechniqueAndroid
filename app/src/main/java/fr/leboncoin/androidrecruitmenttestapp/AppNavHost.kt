package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import fr.leboncoin.domain.model.Album
import fr.leboncoin.feature.albums.AlbumsDestination
import fr.leboncoin.feature.albums.albumsScreen
import fr.leboncoin.feature.detail.albumDetailScreen
import fr.leboncoin.feature.detail.navigateToAlbumDetail

/** Connects the features, which do not know about each other. */
@Composable
internal fun AppNavHost(onAlbumOpened: (Album) -> Unit, modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = AlbumsDestination, modifier = modifier) {
        albumsScreen(
            onAlbumClick = { album ->
                onAlbumOpened(album)
                navController.navigateToAlbumDetail(album.id)
            },
        )
        albumDetailScreen(onBack = navController::popBackStack)
    }
}
