package fr.leboncoin.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.delay

/**
 * True for a short time after the screen appears. The second tap of a double tap would otherwise open
 * the item that has just appeared under the finger.
 */
@Composable
fun isWithinDoubleTap(): Boolean {
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var isWithin by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(timeout)
        isWithin = false
    }
    return isWithin
}
