package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adevinta.spark.ExperimentalSparkApi
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.components.textfields.TextField
import com.adevinta.spark.icons.Close
import com.adevinta.spark.icons.SearchOutline
import com.adevinta.spark.icons.SparkIcons

/** Longer than any title. The text is kept in the saved state, which must stay small. */
private const val MAX_QUERY_LENGTH = 200

@OptIn(ExperimentalSparkApi::class)
@Composable
internal fun SearchField(state: TextFieldState, modifier: Modifier = Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    // Spark leaves a fixed 8 dp for the label above the border, so large text needs more.
    val extraLabelSpace = with(LocalDensity.current) { (8.sp.toDp() - 8.dp).coerceAtLeast(0.dp) }
    TextField(
        state = state,
        modifier = modifier.padding(top = extraLabelSpace),
        // Not a placeholder: Spark shows one only while the field has the focus.
        label = stringResource(R.string.albums_search),
        leadingContent = { TextFieldIcon(icon = SparkIcons.SearchOutline, contentDescription = null) },
        trailingContent = if (state.text.isEmpty()) null else {
            {
                TextFieldIconButton(
                    onClick = { state.clearText() },
                    icon = SparkIcons.Close,
                    contentDescription = stringResource(R.string.albums_search_clear),
                )
            }
        },
        inputTransformation = InputTransformation.maxLength(MAX_QUERY_LENGTH),
        // The titles are not in the user's language, so autocorrection would change the words.
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        // The results are already there: the key only closes the keyboard.
        onKeyboardAction = { keyboard?.hide() },
    )
}

/**
 * Shows how many tracks match, and tells screen readers how many items are shown. Always present, so
 * that each change is read.
 */
@Composable
internal fun ResultCount(content: AlbumsContent.Loaded, modifier: Modifier = Modifier) {
    val results = content.search?.tracks
    val count = results?.size ?: content.albums.size
    val description = pluralStringResource(
        if (results == null) R.plurals.albums_count else R.plurals.albums_track_count,
        count,
        count,
    )
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 1.dp)
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        if (!results.isNullOrEmpty()) {
            Text(
                text = description,
                modifier = Modifier.padding(top = 4.dp),
                color = SparkTheme.colors.neutral,
                style = SparkTheme.typography.caption,
            )
        }
    }
}
