package fr.leboncoin.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.appbar.TopAppBar
import com.adevinta.spark.components.buttons.ButtonFilled
import com.adevinta.spark.components.iconbuttons.IconButtonGhost
import com.adevinta.spark.components.icons.Icon
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.placeholder.textPlaceholder
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.components.tags.TagTinted
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ArrowLeft
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.domain.model.Album

private val ScreenPadding = 16.dp
private val SideBySideMinWidth = 600.dp
private val MinImageSize = 160.dp

@Composable
internal fun AlbumDetailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AlbumDetailScreen(uiState = uiState, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSparkApi::class)
@Composable
internal fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    onBack: () -> Unit,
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
                windowInsets = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
    ) { contentPadding ->
        val contentModifier = Modifier.padding(contentPadding)
        when (uiState) {
            AlbumDetailUiState.Loading -> LoadingAlbum(contentModifier)
            AlbumDetailUiState.NotFound -> AlbumNotFound(onBack, contentModifier)
            is AlbumDetailUiState.Content -> AlbumContent(uiState.album, contentModifier)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumContent(album: Album, modifier: Modifier = Modifier) {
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

/** Stacks the image and the text, or puts them side by side on wide screens. */
@Composable
private fun ImageAndText(
    image: @Composable (Modifier) -> Unit,
    text: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scrollModifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding)
        if (windowWidth >= SideBySideMinWidth) {
            // As large as possible while the whole image stays visible.
            val imageSize = minOf(maxWidth / 2, maxHeight - ScreenPadding * 2).coerceAtLeast(MinImageSize)
            Row(scrollModifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                image(Modifier.size(imageSize))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = text,
                )
            }
        } else {
            Column(scrollModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                image(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                text()
            }
        }
    }
}

@Composable
private fun AlbumNotFound(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(sparkIcon = SparkIcons.ImageOutline, contentDescription = null, modifier = Modifier.size(40.dp))
        Text(
            text = stringResource(R.string.detail_not_found_title),
            style = SparkTheme.typography.headline2,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.detail_not_found_message),
            style = SparkTheme.typography.body1,
            textAlign = TextAlign.Center,
        )
        ButtonFilled(
            onClick = onBack,
            text = stringResource(R.string.detail_not_found_action),
            modifier = Modifier.padding(top = 8.dp),
        )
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
private fun ContentPreview() = ScreenPreview(AlbumDetailUiState.Content(previewAlbum))

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(AlbumDetailUiState.Loading)

@Preview
@Composable
private fun NotFoundPreview() = ScreenPreview(AlbumDetailUiState.NotFound)

@Composable
private fun ScreenPreview(uiState: AlbumDetailUiState) {
    SparkTheme { AlbumDetailScreen(uiState = uiState, onBack = {}) }
}
