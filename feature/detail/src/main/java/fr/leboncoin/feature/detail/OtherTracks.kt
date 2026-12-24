package fr.leboncoin.feature.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.buttons.ButtonGhost
import com.adevinta.spark.components.buttons.ButtonIntent
import com.adevinta.spark.components.text.Text
import fr.leboncoin.core.ui.Thumbnail
import fr.leboncoin.domain.model.Track

private val TrackSize = 96.dp

/** The row scrolls to the edges of the screen, so it applies [contentPadding] itself. */
@Composable
internal fun OtherTracks(
    tracks: List<Track>,
    state: LazyListState,
    onTrackClick: (Track) -> Unit,
    onSeeAllClick: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(modifier = Modifier.padding(contentPadding), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.detail_other_tracks),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = SparkTheme.typography.headline2,
            )
            ButtonGhost(
                onClick = onSeeAllClick,
                text = stringResource(R.string.detail_see_all),
                intent = ButtonIntent.Support,
            )
        }
        LazyRow(
            state = state,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = tracks, key = Track::id) { track ->
                OtherTrack(track = track, onClick = { onTrackClick(track) })
            }
        }
    }
}

@Composable
private fun OtherTrack(track: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(TrackSize)
            .clip(SparkTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Thumbnail(
            url = track.thumbnailUrl,
            contentDescription = track.title,
            modifier = Modifier
                .size(TrackSize)
                .clip(SparkTheme.shapes.medium),
        )
        Text(
            text = stringResource(R.string.detail_track_number, track.id),
            color = SparkTheme.colors.neutral,
            style = SparkTheme.typography.caption,
        )
    }
}
