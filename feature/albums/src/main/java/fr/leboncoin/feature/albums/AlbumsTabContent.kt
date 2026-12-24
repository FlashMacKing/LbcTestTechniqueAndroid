package fr.leboncoin.feature.albums

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.buttons.ButtonGhost
import com.adevinta.spark.components.buttons.ButtonIntent
import com.adevinta.spark.components.surface.Surface
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SearchOutline
import com.adevinta.spark.icons.SparkIcons
import com.adevinta.spark.icons.WarningOutline
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.core.ui.TrackGrid
import fr.leboncoin.core.ui.TrackRow
import fr.leboncoin.core.ui.columnsFor
import fr.leboncoin.core.ui.itemGap
import fr.leboncoin.core.ui.withSideMargin
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track

private const val PLACEHOLDER_COUNT = 10

@Composable
internal fun AlbumsTabContent(
    uiState: AlbumsUiState,
    onAlbumClick: (Album) -> Unit,
    onTrackClick: (Track) -> Unit,
    onRefresh: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    when (val content = uiState.content) {
        AlbumsContent.Loading -> LoadingAlbums(contentPadding)
        AlbumsContent.Error -> RefreshBox(uiState.isRefreshing, onRefresh, Modifier.padding(contentPadding)) {
            ScreenMessage(
                icon = SparkIcons.WarningOutline,
                title = stringResource(R.string.albums_error_title),
                message = stringResource(R.string.albums_error_message),
                action = stringResource(R.string.albums_try_again),
                onAction = onRefresh,
            )
        }
        AlbumsContent.Empty -> RefreshBox(uiState.isRefreshing, onRefresh, Modifier.padding(contentPadding)) {
            ScreenMessage(
                icon = SparkIcons.ImageOutline,
                title = stringResource(R.string.albums_empty_title),
                message = stringResource(R.string.albums_empty_message),
                action = stringResource(R.string.albums_try_again),
                onAction = onRefresh,
            )
        }
        is AlbumsContent.Loaded -> {
            // The field owns its text, so a letter typed while the results are updated is never lost.
            val searchState = rememberTextFieldState()
            val currentOnQueryChange by rememberUpdatedState(onQueryChange)
            LaunchedEffect(searchState) {
                snapshotFlow { searchState.text.toString() }.collect { currentOnQueryChange(it) }
            }
            BackHandler(enabled = searchState.text.isNotEmpty()) { searchState.clearText() }

            val sidePadding = Modifier.padding(contentPadding.withSideMargin(bottom = 0.dp, top = 0.dp))
            Column(Modifier.padding(top = contentPadding.calculateTopPadding())) {
                if (content.updateFailed) {
                    UpdateFailedNotice(onRetry = onRefresh, modifier = sidePadding.padding(top = 12.dp))
                }
                SearchField(state = searchState, modifier = sidePadding.fillMaxWidth().padding(vertical = 4.dp))
                ResultCount(content, sidePadding)
                RefreshBox(uiState.isRefreshing, onRefresh) {
                    AlbumsOrResults(
                        content = content,
                        searchState = searchState,
                        onAlbumClick = onAlbumClick,
                        onTrackClick = onTrackClick,
                        onFavoriteChange = onFavoriteChange,
                        contentPadding = contentPadding.withSideMargin(
                            top = 8.dp,
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumsOrResults(
    content: AlbumsContent.Loaded,
    searchState: TextFieldState,
    onAlbumClick: (Album) -> Unit,
    onTrackClick: (Track) -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    // Held outside the condition, so clearing the search returns to the same position.
    val albumsState = rememberLazyGridState()
    val search = content.search
    when {
        search == null -> AlbumGrid(contentPadding, albumsState) {
            items(items = content.albums, key = Album::id) { album ->
                AlbumCard(album = album, onClick = { onAlbumClick(album) })
            }
        }
        search.tracks.isEmpty() -> ScreenMessage(
            icon = SparkIcons.SearchOutline,
            title = stringResource(R.string.albums_no_results_title, search.query),
            message = stringResource(R.string.albums_no_results_message),
            action = stringResource(R.string.albums_search_clear),
            onAction = { searchState.clearText() },
            modifier = Modifier.padding(contentPadding),
            // ResultCount already says that there are 0 tracks.
            announced = false,
        )
        // A new position for each search, so the results start from the top.
        else -> key(search.query) {
            TrackGrid(contentPadding = contentPadding, modifier = Modifier.fillMaxSize()) {
                items(items = search.tracks, key = Track::id) { track ->
                    TrackRow(
                        title = track.title,
                        trackNumber = track.id,
                        albumNumber = track.albumId,
                        thumbnailUrl = track.thumbnailUrl,
                        isFavorite = track.id in search.favoriteIds,
                        onClick = { onTrackClick(track) },
                        onFavoriteChange = { onFavoriteChange(track.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumGrid(
    contentPadding: PaddingValues,
    state: LazyGridState,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columnsFor(narrow = 2, medium = 3, wide = 5)),
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(itemGap),
        verticalArrangement = Arrangement.spacedBy(itemGap),
        userScrollEnabled = userScrollEnabled,
        content = content,
    )
}

/** From Material, because Spark has no pull to refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val refreshing = stringResource(R.string.albums_refreshing)
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // The indicator always exists, so screen readers must skip it when it is hidden.
                    .clearAndSetSemantics {
                        if (isRefreshing) {
                            contentDescription = refreshing
                            liveRegion = LiveRegionMode.Polite
                        }
                    },
                containerColor = SparkTheme.colors.surface,
                color = SparkTheme.colors.main,
            )
        },
        content = { content() },
    )
}

@Composable
private fun LoadingAlbums(contentPadding: PaddingValues) {
    val description = stringResource(R.string.albums_loading)
    AlbumGrid(
        contentPadding = contentPadding.withSideMargin(top = 16.dp),
        state = rememberLazyGridState(),
        // Announced once, instead of once per placeholder.
        modifier = Modifier
            .padding(top = contentPadding.calculateTopPadding())
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        userScrollEnabled = false,
    ) {
        items(PLACEHOLDER_COUNT) { AlbumCardPlaceholder() }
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
