package fr.leboncoin.feature.albums

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.placeholder.textPlaceholder
import com.adevinta.spark.components.text.Text
import fr.leboncoin.core.ui.Thumbnail
import fr.leboncoin.domain.model.Album

@Composable
internal fun AlbumCard(album: Album, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(SparkTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = 4.dp),
    ) {
        Thumbnail(
            url = album.coverUrl,
            // Decorative: the number is read next to it.
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(SparkTheme.shapes.medium),
        )
        Text(
            text = stringResource(R.string.albums_album_number, album.id),
            modifier = Modifier.padding(top = 8.dp),
            style = SparkTheme.typography.subhead,
        )
        Text(
            text = pluralStringResource(R.plurals.albums_track_count, album.trackCount, album.trackCount),
            color = SparkTheme.colors.neutral,
            style = SparkTheme.typography.caption,
        )
    }
}

@Composable
internal fun AlbumCardPlaceholder(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .placeholder(visible = true)
        )
        Box(
            Modifier
                .fillMaxWidth(fraction = 0.6f)
                .height(16.dp)
                .textPlaceholder(visible = true)
        )
    }
}
