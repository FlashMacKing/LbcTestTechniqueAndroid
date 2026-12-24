package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.scaffold.Scaffold
import com.adevinta.spark.components.snackbars.SnackbarHost
import com.adevinta.spark.components.snackbars.SnackbarHostState
import com.adevinta.spark.components.tab.Tab
import com.adevinta.spark.components.tab.TabGroup
import fr.leboncoin.core.ui.isWithinDoubleTap
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track

private enum class AlbumsTab { Albums, Favorites }

@Composable
internal fun AlbumsRoute(
    onAlbumClick: (Album) -> Unit,
    onTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
    albumsViewModel: AlbumsViewModel = hiltViewModel(),
    favoritesViewModel: FavoritesViewModel = hiltViewModel(),
) {
    val albums by albumsViewModel.uiState.collectAsStateWithLifecycle()
    val favorites by favoritesViewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { albumsViewModel.refreshIfOld() }
    AlbumsScreen(
        albums = albums,
        favorites = favorites,
        // Undo would otherwise be offered again on return, long after the removal.
        onAlbumClick = { album ->
            favoritesViewModel.forgetRemoved()
            onAlbumClick(album)
        },
        onTrackClick = { track ->
            favoritesViewModel.forgetRemoved()
            onTrackClick(track)
        },
        onRefresh = albumsViewModel::refresh,
        onQueryChange = albumsViewModel::setQuery,
        onFavoriteChange = albumsViewModel::setFavorite,
        onRemoveFavorite = favoritesViewModel::remove,
        onUndoRemove = favoritesViewModel::undoRemove,
        onUndoExpired = favoritesViewModel::forgetRemoved,
        modifier = modifier,
    )
}

@Composable
internal fun AlbumsScreen(
    albums: AlbumsUiState,
    favorites: FavoritesUiState,
    onAlbumClick: (Album) -> Unit,
    onTrackClick: (Track) -> Unit,
    onRefresh: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFavoriteChange: (id: Int, isFavorite: Boolean) -> Unit,
    onRemoveFavorite: (id: Int) -> Unit,
    onUndoRemove: () -> Unit,
    onUndoExpired: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AlbumsTab.Albums) }
    // The second tap of a double tap must not act on what has just moved under the finger.
    val canBeDoubleTap = isWithinDoubleTap(
        listOf(
            selectedTab,
            albums.content.layout(),
            // A heart in the results moves nothing, so the next one can be tapped at once.
            if (selectedTab == AlbumsTab.Favorites) favorites else favorites.removedId,
        )
    )
    // Keeps the position and the search text of the tab that is not shown.
    val tabStates = rememberSaveableStateHolder()
    // The default insets ignore the camera cutout, which covers content in landscape.
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = modifier,
        // The keyboard must not hide the last results.
        contentWindowInsets = insets.union(WindowInsets.ime),
        topBar = {
            Tabs(
                selected = selectedTab,
                onSelect = { selectedTab = it },
                onRefresh = onRefresh,
                modifier = Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
            )
        },
        // Outside the tabs, so Undo remains while the user looks at the other one.
        snackbarHost = { UndoMessage(favorites.removedId, onUndoRemove, onUndoExpired) },
    ) { contentPadding ->
        // Not the enum itself: its hash is part of the saved key, and changes when the process restarts.
        tabStates.SaveableStateProvider(selectedTab.name) {
            when (selectedTab) {
                AlbumsTab.Albums -> AlbumsTabContent(
                    uiState = albums,
                    onAlbumClick = { if (!canBeDoubleTap) onAlbumClick(it) },
                    onTrackClick = { if (!canBeDoubleTap) onTrackClick(it) },
                    onRefresh = onRefresh,
                    onQueryChange = onQueryChange,
                    onFavoriteChange = { id, isFavorite -> if (!canBeDoubleTap) onFavoriteChange(id, isFavorite) },
                    contentPadding = contentPadding,
                )
                AlbumsTab.Favorites -> FavoritesTabContent(
                    tracks = favorites.tracks,
                    onTrackClick = { if (!canBeDoubleTap) onTrackClick(it) },
                    onRemove = { if (!canBeDoubleTap) onRemoveFavorite(it) },
                    onBrowseAlbums = { selectedTab = AlbumsTab.Albums },
                    contentPadding = contentPadding,
                )
            }
        }
    }
}

/** Changes when other items take the place of the ones on the screen. */
private fun AlbumsContent.layout(): Any =
    if (this is AlbumsContent.Loaded) Pair(updateFailed, search == null) else this

@Composable
private fun Tabs(
    selected: AlbumsTab,
    onSelect: (AlbumsTab) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = stringResource(R.string.albums_refresh)
    TabGroup(modifier = modifier, selectedTabIndex = selected.ordinal) {
        Tab(
            selected = selected == AlbumsTab.Albums,
            onClick = { onSelect(AlbumsTab.Albums) },
            // A screen reader cannot pull the list down.
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(refresh) {
                        onRefresh()
                        true
                    }
                )
            },
            text = stringResource(R.string.albums_tab),
        )
        Tab(
            selected = selected == AlbumsTab.Favorites,
            onClick = { onSelect(AlbumsTab.Favorites) },
            text = stringResource(R.string.albums_favorites_tab),
        )
    }
}

@Composable
private fun UndoMessage(removedId: Int?, onUndo: () -> Unit, onExpired: () -> Unit) {
    val hostState = remember { SnackbarHostState() }
    val message = stringResource(R.string.albums_favorite_removed)
    val undo = stringResource(R.string.albums_favorite_undo)
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnExpired by rememberUpdatedState(onExpired)
    LaunchedEffect(removedId) {
        if (removedId == null) return@LaunchedEffect
        when (hostState.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Long)) {
            SnackbarResult.ActionPerformed -> currentOnUndo()
            SnackbarResult.Dismissed -> currentOnExpired()
        }
    }
    SnackbarHost(hostState)
}

private val previewAlbums = List(6) { Album(id = it + 1, trackCount = 50, coverUrl = "") }

private val previewTracks = List(3) { index ->
    Track(id = index + 1, albumId = 1, title = "accusamus beatae ad facilis", imageUrl = "", thumbnailUrl = "")
}

@Preview
@Preview(widthDp = 891, heightDp = 411)
@Preview(widthDp = 320, fontScale = 2f)
@Composable
private fun AlbumsPreview() = ScreenPreview(AlbumsContent.Loaded(previewAlbums, updateFailed = false))

@Preview
@Composable
private fun SearchPreview() = ScreenPreview(
    AlbumsContent.Loaded(previewAlbums, updateFailed = false, search = SearchResults("beatae", previewTracks))
)

@Preview
@Composable
private fun NoResultsPreview() = ScreenPreview(
    AlbumsContent.Loaded(previewAlbums, updateFailed = false, search = SearchResults("xyz", emptyList()))
)

@Preview(fontScale = 1.3f)
@Composable
private fun UpdateFailedPreview() = ScreenPreview(AlbumsContent.Loaded(previewAlbums, updateFailed = true))

@Preview
@Composable
private fun LoadingPreview() = ScreenPreview(AlbumsContent.Loading)

@Preview
@Composable
private fun ErrorPreview() = ScreenPreview(AlbumsContent.Error)

@Preview
@Composable
private fun EmptyPreview() = ScreenPreview(AlbumsContent.Empty)

@Composable
private fun ScreenPreview(content: AlbumsContent) {
    SparkTheme {
        AlbumsScreen(
            albums = AlbumsUiState(content),
            favorites = FavoritesUiState(),
            onAlbumClick = {},
            onTrackClick = {},
            onRefresh = {},
            onQueryChange = {},
            onFavoriteChange = { _, _ -> },
            onRemoveFavorite = {},
            onUndoRemove = {},
            onUndoExpired = {},
        )
    }
}
