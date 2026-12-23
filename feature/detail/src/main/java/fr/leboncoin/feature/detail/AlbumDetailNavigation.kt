package fr.leboncoin.feature.detail

import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

fun NavController.navigateToAlbumDetail(id: Int) = navigate(AlbumDetailDestination(id))

fun NavGraphBuilder.albumDetailScreen(onBack: () -> Unit) {
    composable<AlbumDetailDestination> {
        // A second tap during the closing animation would also close the list. Not dropUnlessResumed:
        // it would ignore taps until the opening animation ends.
        AlbumDetailRoute(onBack = dropUnlessStarted(block = onBack))
    }
}
