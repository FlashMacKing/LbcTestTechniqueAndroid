package fr.leboncoin.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adevinta.spark.tokens.Layout

/** The horizontal space between two items. Spark's own gutter is too narrow for covers on a phone. */
val itemGap: Dp
    @Composable get() = Layout.gutter.coerceAtLeast(16.dp)

/** Picks a number of columns for a phone, for 600 dp and for 840 dp, the steps Spark uses for its margins. */
@Composable
fun columnsFor(narrow: Int, medium: Int, wide: Int): Int = when (Layout.columns) {
    4 -> narrow
    8 -> medium
    else -> wide
}

/** These insets, plus Spark's side margin for the width of the window. */
@Composable
fun PaddingValues.withSideMargin(top: Dp = calculateTopPadding(), bottom: Dp = calculateBottomPadding()): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection) + Layout.bodyMargin,
        top = top,
        end = calculateEndPadding(layoutDirection) + Layout.bodyMargin,
        bottom = bottom,
    )
}

/** Lays out [TrackRow]s in one column, or in two on wide screens. */
@Composable
fun TrackGrid(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    userScrollEnabled: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columnsFor(narrow = 1, medium = 2, wide = 2)),
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(itemGap),
        userScrollEnabled = userScrollEnabled,
        content = content,
    )
}
