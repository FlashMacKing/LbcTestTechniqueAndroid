package fr.leboncoin.androidrecruitmenttestapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
        // The app is light, even when the phone is dark. Without this, the icons would follow the phone.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { false },
        )

        // Navigation follows its own extras from any intent, and any app can start this activity.
        // The app has no deep links, so what the intent carries is dropped.
        intent.replaceExtras(null as Bundle?)
        intent.data = null

        setContent {
            SparkTheme {
                Box {
                    AppNavHost(
                        onAlbumOpened = { analyticsHelper.trackScreenView("Album") },
                        onTrackOpened = { track ->
                            analyticsHelper.trackSelection(track.id.toString())
                            analyticsHelper.trackScreenView("Details")
                        },
                    )
                    StatusBarBackground()
                }
            }
        }
    }

    private companion object {
        /** Behind the navigation buttons, with the default values of `enableEdgeToEdge`. */
        val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)

        /** For Android 7, which can only draw white buttons. */
        val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}

/** From Android 15, an app cannot colour the status bar itself, so this is drawn behind it. */
@Composable
private fun StatusBarBackground() {
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(SparkTheme.colors.main)
    )
}
