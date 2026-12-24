package fr.leboncoin.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.icons.Icon
import com.adevinta.spark.components.surface.Surface
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons
import fr.leboncoin.domain.model.Track

private val TrackSize = 96.dp

/** The row scrolls to the edges of the screen, so it applies [contentPadding] itself. */
@Composable
internal fun OtherTracks(
    tracks: List<Track>,
    state: LazyListState,
    onTrackClick: (Track) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_other_tracks),
            modifier = Modifier
                .padding(contentPadding)
                .semantics { heading() },
            style = SparkTheme.typography.headline2,
        )
        LazyRow(
            state = state,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = tracks, key = Track::id) { track ->
                TrackThumbnail(track = track, onClick = { onTrackClick(track) })
            }
        }
    }
}

@Composable
private fun TrackThumbnail(track: Track, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(TrackSize)
            .semantics { role = Role.Button },
        shape = SparkTheme.shapes.medium,
        color = SparkTheme.colors.neutralContainer,
    ) {
        // Seen until the image covers it, and offline when the image was never loaded.
        Box(contentAlignment = Alignment.Center) {
            Icon(sparkIcon = SparkIcons.ImageOutline, contentDescription = null)
        }
        AsyncImage(
            model = track.thumbnailUrl,
            contentDescription = track.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}
