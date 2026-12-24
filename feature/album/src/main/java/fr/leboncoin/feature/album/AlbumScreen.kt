package fr.leboncoin.feature.album

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.appbar.TopAppBar
import com.adevinta.spark.components.iconbuttons.IconButtonGhost
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ArrowLeft
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.core.ui.TrackGrid
import fr.leboncoin.core.ui.TrackRow
import fr.leboncoin.core.ui.TrackRowPlaceholder
import fr.leboncoin.core.ui.isWithinDoubleTap
import fr.leboncoin.core.ui.withSideMargin
import fr.leboncoin.domain.model.Track

private const val PLACEHOLDER_COUNT = 8

@Composable
internal fun AlbumRoute(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val canBeDoubleTap = isWithinDoubleTap()
    AlbumScreen(
        albumId = viewModel.albumId,
        uiState = uiState,
        onBack = onBack,
        onBackToAlbums = onBackToAlbums,
        onTrackClick = { if (!canBeDoubleTap) onTrackClick(it) },
        onFavoriteChange = { id, isFavorite -> if (!canBeDoubleTap) viewModel.setFavorite(id, isFavorite) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSparkApi::class)
@Composable
internal fun AlbumScreen(
    albumId: Int,
    uiState: AlbumUiState,
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The default insets ignore the camera cutout, which covers content in landscape.
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = modifier,
        contentWindowInsets = insets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.album_title, albumId)) },
                navigationIcon = {
                    IconButtonGhost(
                        icon = SparkIcons.ArrowLeft,
                        onClick = onBack,
                        contentDescription = stringResource(R.string.album_back),
                    )
                },
                windowInsets = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
    ) { contentPadding ->
        when (uiState) {
            AlbumUiState.Loading -> LoadingTracks(contentPadding)
            AlbumUiState.NotFound -> ScreenMessage(
                icon = SparkIcons.ImageOutline,
                title = stringResource(R.string.album_not_found_title),
                message = stringResource(R.string.album_not_found_message),
                action = stringResource(R.string.album_not_found_action),
                onAction = onBackToAlbums,
                modifier = Modifier.padding(contentPadding),
            )
            is AlbumUiState.Content -> Tracks(uiState, onTrackClick, onFavoriteChange, contentPadding)
        }
    }
}

@Composable
private fun Tracks(
    content: AlbumUiState.Content,
    onTrackClick: (Track) -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    TrackGrid(
        modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
        contentPadding = contentPadding.withSideMargin(
            top = 0.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            val count = content.tracks.size
            Text(
                text = pluralStringResource(R.plurals.album_track_count, count, count),
                modifier = Modifier.padding(bottom = 8.dp),
                color = SparkTheme.colors.neutral,
                style = SparkTheme.typography.caption,
            )
        }
        items(items = content.tracks, key = Track::id) { track ->
            TrackRow(
                title = track.title,
                trackNumber = track.id,
                thumbnailUrl = track.thumbnailUrl,
                isFavorite = track.id in content.favoriteIds,
                onClick = { onTrackClick(track) },
                onFavoriteChange = { onFavoriteChange(track.id, it) },
            )
        }
    }
}

@Composable
private fun LoadingTracks(contentPadding: PaddingValues) {
    val description = stringResource(R.string.album_loading)
    TrackGrid(
        contentPadding = contentPadding.withSideMargin(),
        // Announced once, instead of once per placeholder.
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        userScrollEnabled = false,
    ) {
        items(PLACEHOLDER_COUNT) { TrackRowPlaceholder() }
    }
}

private val previewTracks = List(8) { index ->
    Track(
        id = index + 1,
        albumId = 1,
        title = "accusamus beatae ad facilis cum similique qui sunt",
        imageUrl = "",
        thumbnailUrl = "",
    )
}

@Preview
@Preview(widthDp = 891, heightDp = 411)
@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun ContentPreview() = ScreenPreview(AlbumUiState.Content(previewTracks, favoriteIds = setOf(1)))

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(AlbumUiState.Loading)

@Preview
@Composable
private fun NotFoundPreview() = ScreenPreview(AlbumUiState.NotFound)

@Composable
private fun ScreenPreview(uiState: AlbumUiState) {
    SparkTheme {
        AlbumScreen(
            albumId = 1,
            uiState = uiState,
            onBack = {},
            onBackToAlbums = {},
            onTrackClick = {},
            onFavoriteChange = { _, _ -> },
        )
    }
}
