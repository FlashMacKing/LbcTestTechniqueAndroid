package fr.leboncoin.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.placeholder.textPlaceholder
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.components.tags.TagTinted
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ArrowLeft
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons
import com.adevinta.spark.tokens.Layout
import fr.leboncoin.core.ui.FavoriteButton
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.core.ui.columnsFor
import fr.leboncoin.domain.model.Track

private val ScreenPadding = 16.dp
private val MinImageSize = 160.dp

@Composable
internal fun TrackDetailRoute(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onAlbumClick: (albumId: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrackDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TrackDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onBackToAlbums = onBackToAlbums,
        onFavoriteChange = viewModel::setFavorite,
        onTrackClick = onTrackClick,
        onAlbumClick = onAlbumClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSparkApi::class)
@Composable
internal fun TrackDetailScreen(
    uiState: TrackDetailUiState,
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    onTrackClick: (Track) -> Unit,
    onAlbumClick: (albumId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The default insets ignore the camera cutout, which covers content in landscape.
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = modifier,
        contentWindowInsets = insets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButtonGhost(
                        icon = SparkIcons.ArrowLeft,
                        onClick = onBack,
                        contentDescription = stringResource(R.string.detail_back),
                    )
                },
                actions = {
                    if (uiState is TrackDetailUiState.Content) {
                        FavoriteButton(
                            isFavorite = uiState.isFavorite,
                            title = uiState.track.title,
                            onFavoriteChange = onFavoriteChange,
                        )
                    }
                },
                windowInsets = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
    ) { contentPadding ->
        val contentModifier = Modifier.padding(contentPadding)
        when (uiState) {
            TrackDetailUiState.Loading -> LoadingTrack(contentModifier)
            TrackDetailUiState.NotFound -> ScreenMessage(
                icon = SparkIcons.ImageOutline,
                title = stringResource(R.string.detail_not_found_title),
                message = stringResource(R.string.detail_not_found_message),
                action = stringResource(R.string.detail_not_found_action),
                onAction = onBackToAlbums,
                modifier = contentModifier,
            )
            is TrackDetailUiState.Content -> TrackContent(uiState, onTrackClick, onAlbumClick, contentModifier)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackContent(
    content: TrackDetailUiState.Content,
    onTrackClick: (Track) -> Unit,
    onAlbumClick: (albumId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = content.track
    // After the last track there is no next one, so the row starts at the first.
    val nextTrack = content.otherTracks.indexOfFirst { it.id > track.id }.coerceAtLeast(0)
    // Held here, so the row keeps its position when a rotation changes the layout.
    val tracksState = rememberLazyListState(initialFirstVisibleItemIndex = nextTrack)
    ImageAndText(
        modifier = modifier,
        image = { TrackImage(track.imageUrl, track.thumbnailUrl, it) },
        text = {
            Text(text = track.title, style = SparkTheme.typography.headline2)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TagTinted(text = stringResource(R.string.detail_album_number, track.albumId))
                TagTinted(text = stringResource(R.string.detail_track_number, track.id))
            }
        },
        belowText = { padding ->
            if (content.otherTracks.isNotEmpty()) {
                OtherTracks(
                    tracks = content.otherTracks,
                    state = tracksState,
                    onTrackClick = onTrackClick,
                    onSeeAllClick = { onAlbumClick(track.albumId) },
                    contentPadding = padding,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
    )
}

@Composable
private fun LoadingTrack(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.detail_loading)
    ImageAndText(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        image = { Box(it.placeholder(visible = true)) },
        text = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .textPlaceholder(visible = true)
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction = 0.5f)
                    .height(16.dp)
                    .textPlaceholder(visible = true)
            )
        },
    )
}

/**
 * Stacks the image and the text, or puts them side by side on wide screens.
 *
 * [belowText] can use the whole width up to the edge of the screen. It receives the side padding to apply.
 */
@Composable
private fun ImageAndText(
    image: @Composable (Modifier) -> Unit,
    text: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    belowText: @Composable (PaddingValues) -> Unit = {},
) {
    val sideMargin = Layout.bodyMargin
    val isSideBySide = columnsFor(narrow = 1, medium = 2, wide = 2) == 2
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scrollModifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = ScreenPadding)
        if (isSideBySide) {
            // As large as possible while the whole image stays visible.
            val imageSize = minOf(maxWidth / 2 - sideMargin, maxHeight - ScreenPadding * 2).coerceAtLeast(MinImageSize)
            Row(scrollModifier.padding(start = sideMargin), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                image(Modifier.size(imageSize))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(end = sideMargin),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = text,
                    )
                    belowText(PaddingValues(end = sideMargin))
                }
            }
        } else {
            Column(scrollModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = sideMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    image(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                    text()
                }
                belowText(PaddingValues(horizontal = sideMargin))
            }
        }
    }
}

private val previewTrack = Track(
    id = 1,
    albumId = 1,
    title = "accusamus beatae ad facilis cum similique qui sunt",
    imageUrl = "",
    thumbnailUrl = "",
)

@Preview
@Preview(widthDp = 800, heightDp = 360)
@Preview(fontScale = 1.3f)
@Composable
private fun ContentPreview() = ScreenPreview(
    TrackDetailUiState.Content(
        track = previewTrack,
        isFavorite = true,
        otherTracks = List(5) { previewTrack.copy(id = it + 2) },
    )
)

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(TrackDetailUiState.Loading)

@Preview
@Composable
private fun NotFoundPreview() = ScreenPreview(TrackDetailUiState.NotFound)

@Composable
private fun ScreenPreview(uiState: TrackDetailUiState) {
    SparkTheme {
        TrackDetailScreen(
            uiState = uiState,
            onBack = {},
            onBackToAlbums = {},
            onFavoriteChange = {},
            onTrackClick = {},
            onAlbumClick = {},
        )
    }
}
