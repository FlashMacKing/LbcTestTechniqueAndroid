package fr.leboncoin.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.placeholder.textPlaceholder
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.tokens.highlight

private val ImageSize = 72.dp

/**
 * One track in a list. Custom because a Spark card leaves too little room for the whole title.
 *
 * Give [albumNumber] when the screen does not already name the album.
 */
@Composable
fun TrackRow(
    title: String,
    trackNumber: Int,
    thumbnailUrl: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    albumNumber: Int? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SparkTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(
            url = thumbnailUrl,
            // Decorative: the title is read next to it.
            contentDescription = null,
            modifier = Modifier
                .size(ImageSize)
                .clip(SparkTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = SparkTheme.typography.body2.highlight)
            Text(
                text = if (albumNumber == null) {
                    stringResource(R.string.core_ui_track_number, trackNumber)
                } else {
                    stringResource(R.string.core_ui_album_and_track_number, albumNumber, trackNumber)
                },
                color = SparkTheme.colors.neutral,
                style = SparkTheme.typography.caption,
            )
        }
        FavoriteButton(isFavorite = isFavorite, title = title, onFavoriteChange = onFavoriteChange)
    }
}

/** Has the size of a [TrackRow], so nothing moves when the tracks arrive. */
@Composable
fun TrackRowPlaceholder(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(ImageSize)
                .placeholder(visible = true)
        )
        Box(
            Modifier
                .weight(1f)
                .height(16.dp)
                .textPlaceholder(visible = true)
        )
    }
}
