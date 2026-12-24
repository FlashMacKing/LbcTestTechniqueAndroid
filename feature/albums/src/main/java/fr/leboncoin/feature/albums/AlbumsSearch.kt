package fr.leboncoin.feature.albums

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adevinta.spark.ExperimentalSparkApi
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

/** Tells screen readers how many albums are shown. Not visible, and always present so that each change is read. */
@Composable
internal fun AlbumCount(count: Int, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.albums_count, count, count)
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
    )
}
