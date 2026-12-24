package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.appbar.TopAppBar
import com.adevinta.spark.components.buttons.ButtonGhost
import com.adevinta.spark.components.buttons.ButtonIntent
import com.adevinta.spark.components.chips.ChipSelectable
import com.adevinta.spark.components.iconbuttons.IconButtonGhost
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.components.surface.Surface
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.LikeFill
import com.adevinta.spark.icons.LikeOutline
import com.adevinta.spark.icons.Refresh
import com.adevinta.spark.icons.SearchOutline
import com.adevinta.spark.icons.SparkIcons
import com.adevinta.spark.icons.WarningOutline
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.domain.model.Album

private val ScreenPadding = 16.dp
private val WideWindowMinWidth = 600.dp
private const val PLACEHOLDER_COUNT = 10

@Composable
fun AlbumsRoute(
    onAlbumClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AlbumsScreen(
        uiState = uiState,
        onAlbumClick = onAlbumClick,
        onRefresh = viewModel::refresh,
        onFavoriteChange = viewModel::setFavorite,
        onOnlyFavoritesChange = viewModel::setOnlyFavorites,
        onQueryChange = viewModel::setQuery,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSparkApi::class)
@Composable
internal fun AlbumsScreen(
    uiState: AlbumsUiState,
    onAlbumClick: (Album) -> Unit,
    onRefresh: () -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The default insets ignore the camera cutout, which covers content in landscape.
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = modifier,
        // The keyboard must not hide the last results.
        contentWindowInsets = insets.union(WindowInsets.ime),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.albums_title)) },
                actions = { RefreshButton(isRefreshing = uiState.isRefreshing, onClick = onRefresh) },
                windowInsets = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
    ) { contentPadding ->
        when (val content = uiState.content) {
            AlbumsContent.Loading -> LoadingAlbums(contentPadding)

            AlbumsContent.Error -> ScreenMessage(
                icon = SparkIcons.WarningOutline,
                title = stringResource(R.string.albums_error_title),
                message = stringResource(R.string.albums_error_message),
                action = stringResource(R.string.albums_error_retry),
                onAction = onRefresh,
                modifier = Modifier.padding(contentPadding),
            )

            AlbumsContent.Empty -> ScreenMessage(
                icon = SparkIcons.ImageOutline,
                title = stringResource(R.string.albums_empty_title),
                message = stringResource(R.string.albums_empty_message),
                action = stringResource(R.string.albums_refresh),
                onAction = onRefresh,
                modifier = Modifier.padding(contentPadding),
            )

            is AlbumsContent.Albums -> AlbumsList(
                content = content,
                onAlbumClick = onAlbumClick,
                onRetry = onRefresh,
                onFavoriteChange = onFavoriteChange,
                onOnlyFavoritesChange = onOnlyFavoritesChange,
                onQueryChange = onQueryChange,
                contentPadding = contentPadding,
            )
        }
    }
}

/** Spark drops the label while its button is loading, so the semantics are set here. */
@Composable
private fun RefreshButton(isRefreshing: Boolean, onClick: () -> Unit) {
    val label = stringResource(R.string.albums_refresh)
    val refreshing = stringResource(R.string.albums_refreshing)
    IconButtonGhost(
        icon = SparkIcons.Refresh,
        onClick = onClick,
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = label
            role = Role.Button
            if (isRefreshing) stateDescription = refreshing
            onClick {
                onClick()
                true
            }
        },
        isLoading = isRefreshing,
        contentDescription = label,
    )
}

@Composable
private fun AlbumsList(
    content: AlbumsContent.Albums,
    onAlbumClick: (Album) -> Unit,
    onRetry: () -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val layoutDirection = LocalLayoutDirection.current
    val sidePadding = Modifier.padding(
        start = contentPadding.calculateStartPadding(layoutDirection) + ScreenPadding,
        end = contentPadding.calculateEndPadding(layoutDirection) + ScreenPadding,
    )
    // One state per list, so turning the filter off returns to the same position.
    val allState = rememberLazyGridState()
    val favoritesState = rememberLazyGridState()
    val query = content.query.trim()
    // A new state for each search, so the results start from the top.
    val resultsState = key(query, content.onlyFavorites) { rememberLazyGridState() }
    // The field owns its text, so a letter typed while the list is updated is never lost.
    val searchState = rememberTextFieldState(content.query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }.collect { currentOnQueryChange(it) }
    }
    Column(Modifier.padding(top = contentPadding.calculateTopPadding())) {
        if (content.updateFailed) {
            UpdateFailedNotice(onRetry = onRetry, modifier = sidePadding)
        }
        if (isWideWindow()) {
            Row(
                modifier = sidePadding,
                horizontalArrangement = Arrangement.spacedBy(ScreenPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchField(state = searchState, modifier = Modifier.weight(1f))
                FavoritesFilter(selected = content.onlyFavorites, onChange = onOnlyFavoritesChange)
            }
        } else {
            SearchField(state = searchState, modifier = sidePadding.fillMaxWidth())
            FavoritesFilter(
                selected = content.onlyFavorites,
                onChange = onOnlyFavoritesChange,
                modifier = sidePadding.padding(vertical = 2.dp),
            )
        }
        AlbumCount(content.albums.size)
        if (content.albums.isEmpty() && query.isNotEmpty()) {
            ScreenMessage(
                icon = SparkIcons.SearchOutline,
                title = stringResource(R.string.albums_no_results_title, query),
                message = stringResource(R.string.albums_no_results_message),
                action = stringResource(R.string.albums_search_clear),
                onAction = { searchState.clearText() },
                modifier = sidePadding.padding(bottom = contentPadding.calculateBottomPadding()),
            )
            return@Column
        }
        if (content.albums.isEmpty()) {
            ScreenMessage(
                icon = SparkIcons.LikeOutline,
                title = stringResource(R.string.albums_no_favorites_title),
                message = stringResource(R.string.albums_no_favorites_message),
                action = stringResource(R.string.albums_no_favorites_action),
                onAction = { onOnlyFavoritesChange(false) },
                modifier = sidePadding.padding(bottom = contentPadding.calculateBottomPadding()),
            )
            return@Column
        }
        LazyVerticalGrid(
            columns = albumColumns(),
            state = when {
                query.isNotEmpty() -> resultsState
                content.onlyFavorites -> favoritesState
                else -> allState
            },
            contentPadding = gridPadding(contentPadding, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ScreenPadding),
        ) {
            items(items = content.albums, key = Album::id) { album ->
                AlbumItem(
                    album = album,
                    isFavorite = album.id in content.favoriteIds,
                    onClick = onAlbumClick,
                    onFavoriteChange = { onFavoriteChange(album.id, it) },
                )
            }
        }
    }
}

@Composable
private fun FavoritesFilter(selected: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    ChipSelectable(
        selected = selected,
        onClick = { onChange(!selected) },
        text = stringResource(R.string.albums_only_favorites),
        modifier = modifier,
        leadingIcon = if (selected) SparkIcons.LikeFill else SparkIcons.LikeOutline,
    )
}

@Composable
private fun LoadingAlbums(contentPadding: PaddingValues) {
    val description = stringResource(R.string.albums_loading)
    LazyVerticalGrid(
        columns = albumColumns(),
        // Announced once, instead of once per placeholder.
        modifier = Modifier
            .padding(top = contentPadding.calculateTopPadding())
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        contentPadding = gridPadding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ScreenPadding),
        userScrollEnabled = false,
    ) {
        items(PLACEHOLDER_COUNT) { AlbumItemPlaceholder() }
    }
}

/** Custom because Spark has no banner, and a snackbar would disappear while the problem remains. */
@Composable
private fun UpdateFailedNotice(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = SparkTheme.shapes.medium,
        color = SparkTheme.colors.alertContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.albums_update_failed),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                style = SparkTheme.typography.body2,
            )
            ButtonGhost(
                onClick = onRetry,
                text = stringResource(R.string.albums_update_retry),
                intent = ButtonIntent.Neutral,
            )
        }
    }
}

@Composable
private fun albumColumns() = GridCells.Fixed(if (isWideWindow()) 2 else 1)

@Composable
private fun isWideWindow(): Boolean {
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return windowWidth >= WideWindowMinWidth
}

/** The top inset is applied outside the grid, so that the notice sits between the bar and the grid. */
@Composable
private fun gridPadding(contentPadding: PaddingValues, top: Dp = ScreenPadding): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + ScreenPadding,
        top = top,
        end = contentPadding.calculateEndPadding(layoutDirection) + ScreenPadding,
        bottom = contentPadding.calculateBottomPadding() + ScreenPadding,
    )
}

private val previewAlbums = List(6) { index ->
    Album(id = index + 1, albumId = 1, title = "accusamus beatae ad facilis", imageUrl = "", thumbnailUrl = "")
}

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(AlbumsUiState(isRefreshing = true))

@Preview
@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun AlbumsPreview() =
    ScreenPreview(AlbumsUiState(AlbumsContent.Albums(previewAlbums, updateFailed = false, favoriteIds = setOf(1, 3))))

@Preview
@Composable
private fun NoFavoritesPreview() =
    ScreenPreview(AlbumsUiState(AlbumsContent.Albums(emptyList(), updateFailed = false, onlyFavorites = true)))

@Preview
@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun NoResultsPreview() =
    ScreenPreview(AlbumsUiState(AlbumsContent.Albums(emptyList(), updateFailed = false, query = "xyz")))

@Preview(fontScale = 1.3f)
@Composable
private fun UpdateFailedPreview() =
    ScreenPreview(AlbumsUiState(AlbumsContent.Albums(previewAlbums, updateFailed = true)))

@Preview
@Composable
private fun ErrorPreview() = ScreenPreview(AlbumsUiState(AlbumsContent.Error))

@Preview
@Composable
private fun EmptyPreview() = ScreenPreview(AlbumsUiState(AlbumsContent.Empty))

@Composable
private fun ScreenPreview(uiState: AlbumsUiState) {
    SparkTheme {
        AlbumsScreen(
            uiState = uiState,
            onAlbumClick = {},
            onRefresh = {},
            onFavoriteChange = { _, _ -> },
            onOnlyFavoritesChange = {},
            onQueryChange = {},
        )
    }
}
