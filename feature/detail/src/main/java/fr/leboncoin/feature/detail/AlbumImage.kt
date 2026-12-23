package fr.leboncoin.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.buttons.ButtonGhost
import com.adevinta.spark.components.buttons.ButtonIntent
import com.adevinta.spark.components.icons.Icon
import com.adevinta.spark.components.placeholder.placeholder
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons

private enum class ImageStatus { Loading, Loaded, Failed }

/**
 * The large image, drawn over the small one from the list. The small one is often already on the
 * phone, so it fills the wait and stays when the large one cannot be loaded.
 *
 * Decorative: the title is read next to it.
 */
@Composable
internal fun AlbumImage(imageUrl: String, thumbnailUrl: String, modifier: Modifier = Modifier) {
    var attempt by remember { mutableIntStateOf(0) }

    Box(modifier.clip(SparkTheme.shapes.large)) {
        // A new attempt recreates the images, which loads them again.
        key(imageUrl, thumbnailUrl, attempt) {
            var thumbnail by remember { mutableStateOf(ImageStatus.Loading) }
            var image by remember { mutableStateOf(ImageStatus.Loading) }

            if (image == ImageStatus.Failed && thumbnail == ImageStatus.Failed) {
                ImageError(onRetry = { attempt++ }, modifier = Modifier.matchParentSize())
            } else {
                if (image != ImageStatus.Loaded && thumbnail != ImageStatus.Loaded) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .placeholder(visible = true)
                    )
                }
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    onSuccess = { thumbnail = ImageStatus.Loaded },
                    onError = { thumbnail = ImageStatus.Failed },
                    contentScale = ContentScale.Crop,
                )
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    onSuccess = { image = ImageStatus.Loaded },
                    onError = { image = ImageStatus.Failed },
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
private fun ImageError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(SparkTheme.colors.neutralContainer)
            // Keeps Retry reachable when very large text does not fit.
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(sparkIcon = SparkIcons.ImageOutline, contentDescription = null)
        Text(
            text = stringResource(R.string.detail_image_error),
            style = SparkTheme.typography.body2,
            textAlign = TextAlign.Center,
        )
        ButtonGhost(
            onClick = onRetry,
            text = stringResource(R.string.detail_image_retry),
            intent = ButtonIntent.Neutral,
        )
    }
}
