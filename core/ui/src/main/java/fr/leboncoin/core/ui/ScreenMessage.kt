package fr.leboncoin.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adevinta.spark.SparkTheme
import com.adevinta.spark.components.buttons.ButtonFilled
import com.adevinta.spark.components.icons.Icon
import com.adevinta.spark.components.text.Text
import com.adevinta.spark.icons.SparkIcon

/**
 * Fills the screen when there is no content to show. Scrolls when large text does not fit.
 * Screen readers announce the title, unless [announced] is false because something else already does.
 */
@Composable
fun ScreenMessage(
    icon: SparkIcon,
    title: String,
    message: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    announced: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(sparkIcon = icon, contentDescription = null, modifier = Modifier.size(40.dp))
        Text(
            text = title,
            modifier = Modifier.semantics { if (announced) liveRegion = LiveRegionMode.Polite },
            style = SparkTheme.typography.headline2,
            textAlign = TextAlign.Center,
        )
        Text(text = message, style = SparkTheme.typography.body1, textAlign = TextAlign.Center)
        ButtonFilled(onClick = onAction, text = action, modifier = Modifier.padding(top = 8.dp))
    }
}
