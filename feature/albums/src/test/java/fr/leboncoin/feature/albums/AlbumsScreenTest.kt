package fr.leboncoin.feature.albums

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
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
    private val favoriteChanges = mutableListOf<Pair<Int, Boolean>>()
    private val filterChanges = mutableListOf<Boolean>()
    private val albums = List(2) { index ->
        Album(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
    }

    @Test
    fun `loading is announced`() {
        show(AlbumsContent.Loading)

        composeRule.onNodeWithContentDescription("Loading albums").assertIsDisplayed().assert(isPoliteLiveRegion)
    }

    @Test
    fun `an album opens when it is tapped`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        composeRule.onNodeWithText("title 2").performClick()

        assertEquals(listOf(albums[1]), clickedAlbums)
        composeRule.onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun `an album opens when its number is tapped`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        composeRule.onNodeWithText("Track #2", useUnmergedTree = true).performClick()

        assertEquals(listOf(albums[1]), clickedAlbums)
    }

    @Test
    fun `a heart changes the favourite without opening the album`() {
        show(AlbumsContent.Albums(albums, updateFailed = false, favoriteIds = setOf(1)))

        composeRule.onNodeWithContentDescription("Favourite: title 1").assertIsOn().performClick()
        composeRule.onNodeWithContentDescription("Favourite: title 2").assertIsOff().performClick()

        assertEquals(listOf(1 to false, 2 to true), favoriteChanges)
        assertEquals(emptyList<Album>(), clickedAlbums)
    }

    @Test
    fun `the filter can be turned on`() {
        show(AlbumsContent.Albums(albums, updateFailed = false))

        composeRule.onNodeWithText("Favourites").assertIsNotSelected().performClick()

        assertEquals(listOf(true), filterChanges)
    }

    @Test
    fun `without favourites, the filter offers to show all albums`() {
        show(AlbumsContent.Albums(emptyList(), updateFailed = false, onlyFavorites = true))

        composeRule.onNodeWithText("No favourites yet").assertIsDisplayed()
        composeRule.onNodeWithText("Show all albums").performClick()

        assertEquals(listOf(false), filterChanges)
    }

    @Test
    fun `the filter keeps the failed update notice`() {
        show(AlbumsContent.Albums(albums, updateFailed = true, favoriteIds = setOf(1, 2), onlyFavorites = true))

        composeRule.onNodeWithText("Favourites").assertIsSelected()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun `there is no filter without albums`() {
        var content: AlbumsContent by mutableStateOf(AlbumsContent.Loading)
        composeRule.setContent {
            SparkTheme {
                AlbumsScreen(
                    uiState = AlbumsUiState(content),
                    onAlbumClick = {},
                    onRefresh = {},
                    onFavoriteChange = { _, _ -> },
                    onOnlyFavoritesChange = {},
                )
            }
        }

        listOf(AlbumsContent.Loading, AlbumsContent.Error, AlbumsContent.Empty).forEach {
            content = it
            composeRule.onNodeWithText("Favourites").assertDoesNotExist()
        }
    }

    @Test
    fun `turning the filter off returns to the same position`() {
        val many = List(50) { albums.first().copy(id = it + 1, title = "title ${it + 1}") }
        var onlyFavorites by mutableStateOf(false)
        composeRule.setContent {
            SparkTheme {
                AlbumsScreen(
                    uiState = AlbumsUiState(
                        AlbumsContent.Albums(
                            albums = if (onlyFavorites) many.take(1) else many,
                            updateFailed = false,
                            onlyFavorites = onlyFavorites,
                        )
                    ),
                    onAlbumClick = {},
                    onRefresh = {},
                    onFavoriteChange = { _, _ -> },
                    onOnlyFavoritesChange = { onlyFavorites = it },
                )
            }
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)

        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        composeRule.onNodeWithText("Favourites").performClick()

        composeRule.onNodeWithText("title 31").assertIsDisplayed()
    }

    @Test
    fun `a failed update is announced`() {
        show(AlbumsContent.Albums(albums, updateFailed = true))

        composeRule.onNode(isPoliteLiveRegion).assertIsDisplayed()
    }

    @Test
    fun `the refresh button keeps its label while refreshing`() {
        show(AlbumsContent.Albums(albums, updateFailed = false), isRefreshing = true)

        composeRule.onNodeWithContentDescription("Refresh")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Updating"))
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

    private val isPoliteLiveRegion =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(content: AlbumsContent, isRefreshing: Boolean = false) = composeRule.setContent {
        SparkTheme {
            AlbumsScreen(
                uiState = AlbumsUiState(content, isRefreshing),
                onAlbumClick = { clickedAlbums += it },
                onRefresh = { refreshCount++ },
                onFavoriteChange = { id, isFavorite -> favoriteChanges += id to isFavorite },
                onOnlyFavoritesChange = { filterChanges += it },
            )
        }
    }
}
