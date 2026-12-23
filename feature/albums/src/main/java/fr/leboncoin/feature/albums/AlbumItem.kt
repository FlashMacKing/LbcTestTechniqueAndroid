package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.card.Card
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.placeholder.textPlaceholder
import com.adevinta.spark.components.tags.TagTinted
import com.adevinta.spark.components.text.Text
import fr.leboncoin.domain.model.Album

private val ItemSize = 120.dp
private val TextPadding = 14.dp

@OptIn(ExperimentalSparkApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun AlbumItem(
    album: Album,
    onClick: (Album) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = { onClick(album) },
    ) {
        // Grows with large text instead of cutting it off.
        Row(Modifier.height(IntrinsicSize.Min)) {
            Thumbnail(
                url = album.thumbnailUrl,
                modifier = Modifier
                    .width(ItemSize)
                    .fillMaxHeight(),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ItemSize)
                    .padding(TextPadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = album.title,
                    style = SparkTheme.typography.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Tags, not chips: a Spark chip is always clickable and would swallow the tap.
                    TagTinted(text = stringResource(R.string.albums_album_number, album.albumId))
                    TagTinted(text = stringResource(R.string.albums_track_number, album.id))
                }
            }
        }
    }
}

@Composable
internal fun AlbumItemPlaceholder(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .size(ItemSize)
                .placeholder(visible = true)
        )
        Column(
            modifier = Modifier.padding(TextPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .textPlaceholder(visible = true)
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction = 0.6f)
                    .height(16.dp)
                    .textPlaceholder(visible = true)
            )
        }
    }
}

/** Decorative: the title is read next to it. */
@Composable
private fun Thumbnail(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = remember(context, url) {
        ImageRequest.Builder(context)
            .data(url)
            .httpHeaders(NetworkHeaders.Builder().add("User-Agent", "LeboncoinApp/1.0").build())
            .crossfade(true)
            .build()
    }
    // matchParentSize keeps the loaded image from changing the height of the card.
    Box(modifier) {
        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
    }
}
