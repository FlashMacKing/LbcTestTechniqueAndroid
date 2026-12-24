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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import fr.leboncoin.core.ui.FavoriteButton
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.domain.model.Album

private val ScreenPadding = 16.dp
private val SideBySideMinWidth = 600.dp
private val MinImageSize = 160.dp

@Composable
internal fun AlbumDetailRoute(
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onTrackClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AlbumDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onBackToAlbums = onBackToAlbums,
        onFavoriteChange = viewModel::setFavorite,
        onTrackClick = onTrackClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSparkApi::class)
@Composable
internal fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    onBack: () -> Unit,
    onBackToAlbums: () -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    onTrackClick: (Album) -> Unit,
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
                    if (uiState is AlbumDetailUiState.Content) {
                        FavoriteButton(
                            isFavorite = uiState.isFavorite,
                            title = uiState.album.title,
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
            AlbumDetailUiState.Loading -> LoadingAlbum(contentModifier)
            AlbumDetailUiState.NotFound -> ScreenMessage(
                icon = SparkIcons.ImageOutline,
                title = stringResource(R.string.detail_not_found_title),
                message = stringResource(R.string.detail_not_found_message),
                action = stringResource(R.string.detail_not_found_action),
                onAction = onBackToAlbums,
                modifier = contentModifier,
            )
            is AlbumDetailUiState.Content -> AlbumContent(uiState, onTrackClick, contentModifier)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumContent(
    content: AlbumDetailUiState.Content,
    onTrackClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
) {
    val album = content.album
    // After the last track there is no next one, so the row starts at the first.
    val nextTrack = content.otherTracks.indexOfFirst { it.id > album.id }.coerceAtLeast(0)
    // Held here, so the row keeps its position when a rotation changes the layout.
    val tracksState = rememberLazyListState(initialFirstVisibleItemIndex = nextTrack)
    ImageAndText(
        modifier = modifier,
        image = { AlbumImage(album.imageUrl, album.thumbnailUrl, it) },
        text = {
            Text(text = album.title, style = SparkTheme.typography.headline2)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TagTinted(text = stringResource(R.string.detail_album_number, album.albumId))
                TagTinted(text = stringResource(R.string.detail_track_number, album.id))
            }
        },
        belowText = { padding ->
            if (content.otherTracks.isNotEmpty()) {
                OtherTracks(
                    tracks = content.otherTracks,
                    state = tracksState,
                    onTrackClick = onTrackClick,
                    contentPadding = padding,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
    )
}

@Composable
private fun LoadingAlbum(modifier: Modifier = Modifier) {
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
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scrollModifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = ScreenPadding)
        if (windowWidth >= SideBySideMinWidth) {
            // As large as possible while the whole image stays visible.
            val imageSize = minOf(maxWidth / 2, maxHeight - ScreenPadding * 2).coerceAtLeast(MinImageSize)
            Row(scrollModifier.padding(start = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                image(Modifier.size(imageSize))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(end = ScreenPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = text,
                    )
                    belowText(PaddingValues(end = ScreenPadding))
                }
            }
        } else {
            Column(scrollModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    image(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                    text()
                }
                belowText(PaddingValues(horizontal = ScreenPadding))
            }
        }
    }
}

private val previewAlbum = Album(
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
    AlbumDetailUiState.Content(
        album = previewAlbum,
        isFavorite = true,
        otherTracks = List(5) { previewAlbum.copy(id = it + 2) },
    )
)

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(AlbumDetailUiState.Loading)

@Preview
@Composable
private fun NotFoundPreview() = ScreenPreview(AlbumDetailUiState.NotFound)

@Composable
private fun ScreenPreview(uiState: AlbumDetailUiState) {
    SparkTheme {
        AlbumDetailScreen(
            uiState = uiState,
            onBack = {},
            onBackToAlbums = {},
            onFavoriteChange = {},
            onTrackClick = {},
        )
    }
}
