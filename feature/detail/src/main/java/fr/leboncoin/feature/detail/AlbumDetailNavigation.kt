package fr.leboncoin.feature.detail

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** Opens the album once, even when a card is tapped twice. */
fun NavController.navigateToAlbumDetail(id: Int) =
    navigate(AlbumDetailDestination(id)) { launchSingleTop = true }

fun NavGraphBuilder.albumDetailScreen(onBack: () -> Unit) {
    composable<AlbumDetailDestination> {
        // A second tap during the closing animation would also close the list.
        AlbumDetailRoute(onBack = dropUnlessResumed(block = onBack))
    }
}
