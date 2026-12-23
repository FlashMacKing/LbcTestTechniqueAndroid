package fr.leboncoin.feature.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.adevinta.spark.components.image.Illustration

/** Placeholder until the album-detail feature is built. */
@Composable
fun DetailScreen(modifier: Modifier = Modifier) {
    Illustration(
        modifier = modifier.fillMaxSize(),
        painter = painterResource(id = R.drawable.work_in_progress),
        contentDescription = null,
        contentScale = ContentScale.Inside,
    )
}
