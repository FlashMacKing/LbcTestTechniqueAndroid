package fr.leboncoin.feature.albums

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adevinta.spark.SparkTheme
import fr.leboncoin.domain.model.Album
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class AlbumsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var refreshCount = 0
    private val clickedAlbums = mutableListOf<Album>()
    private val albums = List(2) { index ->
        Album(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
    }

    @Test
    fun `loading is announced`() {
        show(AlbumsContent.Loading)

        composeRule.onNodeWithContentDescription("Loading albums").assertIsDisplayed()
    }

    @Test
    fun `an album opens when it is tapped`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        composeRule.onNodeWithText("title 2").performClick()

        assertEquals(listOf(albums[1]), clickedAlbums)
        composeRule.onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun `a failed update keeps the albums and offers a retry`() {
        show(AlbumsContent.Albums(albums, updateFailed = true))

        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        composeRule.onNodeWithText("Couldn't update. Showing saved albums.").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(1, refreshCount)
    }

    @Test
    fun `an error offers to try again`() {
        show(AlbumsContent.Error)

        composeRule.onNodeWithText("Couldn't load albums").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(1, refreshCount)
    }

    @Test
    fun `an empty feed offers to refresh`() {
        show(AlbumsContent.Empty)

        composeRule.onNodeWithText("No albums yet").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh").performClick()

        assertEquals(1, refreshCount)
    }

    @Test
    fun `the top bar refreshes the albums`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        composeRule.onNodeWithContentDescription("Refresh").performClick()

        assertEquals(1, refreshCount)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `narrow screens use one column`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        assertTrue(topOf("title 2") > topOf("title 1"))
    }

    @Test
    @Config(qualifiers = "w600dp-h400dp")
    fun `wide screens use two columns`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        assertEquals(topOf("title 1"), topOf("title 2"))
    }

    private fun topOf(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun show(content: AlbumsContent) = composeRule.setContent {
        SparkTheme {
            AlbumsScreen(
                uiState = AlbumsUiState(content),
                onAlbumClick = { clickedAlbums += it },
                onRefresh = { refreshCount++ },
            )
        }
    }
}
