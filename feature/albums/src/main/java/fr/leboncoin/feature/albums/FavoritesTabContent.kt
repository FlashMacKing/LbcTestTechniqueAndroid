package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.adevinta.spark.icons.LikeOutline
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.core.ui.ScreenMessage
import fr.leboncoin.core.ui.TrackGrid
import fr.leboncoin.core.ui.TrackRow
import fr.leboncoin.core.ui.TrackRowPlaceholder
import fr.leboncoin.core.ui.isWithinDoubleTap
import fr.leboncoin.core.ui.withSideMargin
import fr.leboncoin.domain.model.Track

private const val PLACEHOLDER_COUNT = 3

/** [tracks] is null until the favourites are read. */
@Composable
internal fun FavoritesTabContent(
    tracks: List<Track>?,
    onTrackClick: (Track) -> Unit,
    onRemove: (id: Int) -> Unit,
    onBrowseAlbums: () -> Unit,
    contentPadding: PaddingValues,
) {
    if (tracks != null && tracks.isEmpty()) {
        ScreenMessage(
            icon = SparkIcons.LikeOutline,
            title = stringResource(R.string.albums_no_favorites_title),
            message = stringResource(R.string.albums_no_favorites_message),
            action = stringResource(R.string.albums_no_favorites_action),
            onAction = onBrowseAlbums,
            modifier = Modifier.padding(contentPadding),
        )
        return
    }
    val gridModifier = Modifier
        .fillMaxSize()
        .padding(top = contentPadding.calculateTopPadding())
    val gridPadding = contentPadding.withSideMargin(
        top = 8.dp,
        bottom = contentPadding.calculateBottomPadding() + 16.dp,
    )
    if (tracks == null) {
        val description = stringResource(R.string.albums_favorites_loading)
        TrackGrid(
            contentPadding = gridPadding,
            modifier = gridModifier.clearAndSetSemantics { contentDescription = description },
            userScrollEnabled = false,
        ) {
            items(PLACEHOLDER_COUNT) { TrackRowPlaceholder() }
        }
        return
    }
    val state = rememberLazyGridState()
    // The grid would follow its first track, so a favourite restored above it would stay out of view.
    DisposableEffect(tracks) {
        state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        onDispose {}
    }
    // After a removal, the next heart is under the finger. Only the last removal can be undone.
    val canBeDoubleTap = isWithinDoubleTap(tracks)
    TrackGrid(contentPadding = gridPadding, modifier = gridModifier, state = state) {
        items(items = tracks, key = Track::id) { track ->
            TrackRow(
                title = track.title,
                trackNumber = track.id,
                albumNumber = track.albumId,
                thumbnailUrl = track.thumbnailUrl,
                isFavorite = true,
                onClick = { onTrackClick(track) },
                onFavoriteChange = { if (!canBeDoubleTap) onRemove(track.id) },
            )
        }
    }
}
