package fr.leboncoin.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.icons.Icon
import com.adevinta.spark.icons.ImageOutline
import com.adevinta.spark.icons.SparkIcons

/** Shows an icon until the image covers it, and offline when the image was never loaded. */
@Composable
fun Thumbnail(url: String, contentDescription: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(SparkTheme.colors.neutralContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(sparkIcon = SparkIcons.ImageOutline, contentDescription = null)
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            // Keeps the loaded image from changing the size of the box.
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
    }
}
