package fr.leboncoin.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.components.iconbuttons.IconButtonIntent
import com.adevinta.spark.components.iconbuttons.toggle.IconToggleButtonGhost
import com.adevinta.spark.components.iconbuttons.toggle.IconToggleButtonIcons
import com.adevinta.spark.icons.LikeFill
import com.adevinta.spark.icons.LikeOutline
import com.adevinta.spark.icons.SparkIcons

private val HeartIcons = IconToggleButtonIcons(checked = SparkIcons.LikeFill, unchecked = SparkIcons.LikeOutline)

/** Read with the [title] of its album, because a list shows many identical hearts. */
@OptIn(ExperimentalSparkApi::class)
@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    title: String,
    onFavoriteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    IconToggleButtonGhost(
        checked = isFavorite,
        onCheckedChange = onFavoriteChange,
        icons = HeartIcons,
        modifier = modifier,
        intent = if (isFavorite) IconButtonIntent.Main else IconButtonIntent.Neutral,
        contentDescription = stringResource(R.string.core_ui_favorite, title),
    )
}
