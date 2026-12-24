package fr.leboncoin.androidrecruitmenttestapp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adevinta.spark.tokens.lightSparkColors
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import fr.leboncoin.data.di.RepositoryModule
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@HiltAndroidTest
@UninstallModules(RepositoryModule::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class SystemBarsTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @BindValue
    val repository: AlbumRepository = FakeAlbumRepository()

    @BindValue
    val favorites: FavoriteRepository = FakeFavoriteRepository(FakeAlbumRepository().saved)

    @Test
    fun `the status bar is orange, and only the status bar`() = assertOrangeStatusBar()

    @Test
    @Config(qualifiers = "+night")
    fun `the status bar is the same orange when the phone is dark`() = assertOrangeStatusBar()

    private fun assertOrangeStatusBar() {
        showStatusBar(height = 60)

        val screen = draw()

        assertEquals(lightSparkColors().main, Color(screen[0, 0]))
        assertEquals(lightSparkColors().main, Color(screen[screen.width - 1, 59]))
        assertEquals(Color.White, Color(screen[0, 60]))
    }

    @Test
    fun `the icons suit the app`() = assertReadableIcons()

    @Test
    @Config(qualifiers = "+night")
    fun `the icons suit the app when the phone is dark`() = assertReadableIcons()

    /** White on the orange bar, dark on the light navigation bar. */
    private fun assertReadableIcons() {
        val window = composeRule.activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        assertFalse(controller.isAppearanceLightStatusBars)
        assertTrue(controller.isAppearanceLightNavigationBars)
    }

    private fun showStatusBar(height: Int) = composeRule.runOnUiThread {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, height, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(composeRule.activity.window.decorView, insets)
    }

    /** Drawn by hand, because Robolectric has no display to capture. */
    private fun draw(): Bitmap {
        composeRule.waitForIdle()
        val content = composeRule.activity.findViewById<View>(android.R.id.content)
        return createBitmap(content.width, content.height).also { content.draw(Canvas(it)) }
    }
}
