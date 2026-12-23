package fr.leboncoin.androidrecruitmenttestapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.adevinta.spark.SparkTheme
import dagger.hilt.android.AndroidEntryPoint
import fr.leboncoin.androidrecruitmenttestapp.analytics.AnalyticsHelper
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var analyticsHelper: AnalyticsHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Navigation follows its own extras from any intent, and any app can start this activity.
        // The app has no deep links, so what the intent carries is dropped.
        intent.replaceExtras(null as Bundle?)
        intent.data = null

        setContent {
            SparkTheme {
                AppNavHost(
                    onAlbumOpened = { album ->
                        analyticsHelper.trackSelection(album.id.toString())
                        analyticsHelper.trackScreenView("Details")
                    },
                )
            }
        }
    }
}
