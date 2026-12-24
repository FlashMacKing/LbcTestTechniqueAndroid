package fr.leboncoin.feature.album

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adevinta.spark.SparkTheme
import fr.leboncoin.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class AlbumScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var backCount = 0
    private var backToAlbumsCount = 0
    private val clickedTracks = mutableListOf<Track>()
    private val favoriteChanges = mutableListOf<Pair<Int, Boolean>>()
    private val tracks = List(50) { index ->
        Track(id = index + 51, albumId = 2, title = "title ${index + 51}", imageUrl = "", thumbnailUrl = "")
    }

    @Test
    fun `names the album, counts its tracks and reaches the last one`() {
        show(AlbumUiState.Content(tracks, emptySet()))

        composeRule.onNodeWithText("Album #2").assertIsDisplayed()
        composeRule.onNodeWithText("50 tracks").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(50)
        composeRule.onNodeWithText("title 100").assertIsDisplayed()
    }

    @Test
    fun `a track is one button, read with its title and number, and opens`() {
        show(AlbumUiState.Content(tracks, emptySet()))

        composeRule.onNodeWithText("title 52")
            .assert(hasText("Track #52"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()

        assertEquals(listOf(tracks[1]), clickedTracks)
    }

    @Test
    fun `a heart changes the favourite without opening the track`() {
        show(AlbumUiState.Content(tracks, favoriteIds = setOf(51)))

        composeRule.onNodeWithContentDescription("Favourite: title 51").assertIsOn().performClick()
        composeRule.onNodeWithContentDescription("Favourite: title 52").assertIsOff().performClick()

        assertEquals(listOf(51 to false, 52 to true), favoriteChanges)
        assertEquals(emptyList<Track>(), clickedTracks)
    }

    @Test
    fun `loading is announced`() {
        show(AlbumUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading album").assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `an unknown album offers a way back`() {
        show(AlbumUiState.NotFound)

        composeRule.onNodeWithText("Album not found").assertIsDisplayed()
        composeRule.onNodeWithText("Back to albums").performClick()

        assertEquals(1, backToAlbumsCount)
    }

    @Test
    fun `the back arrow goes back`() {
        show(AlbumUiState.Content(tracks, emptySet()))

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backCount)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `narrow screens use one column and a margin of 16 dp`() {
        show(AlbumUiState.Content(tracks, emptySet()))

        assertEquals(16.dp, boundsOf("title 51").left)
        assertTrue(boundsOf("title 52").top > boundsOf("title 51").top)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp")
    fun `wide screens use two columns and a margin of 64 dp`() {
        show(AlbumUiState.Content(tracks, emptySet()))

        assertEquals(64.dp, boundsOf("title 51").left)
        assertEquals(boundsOf("title 51").top, boundsOf("title 52").top)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `the longest title of the feed is shown whole on a small phone`() {
        val longest = "temporibus commodi et fugit doloremque reprehenderit exercitationem necessitatibus aut"
        show(AlbumUiState.Content(listOf(tracks[0], tracks[1].copy(title = longest)), emptySet()))

        // Taller than a row of 88 dp, because the title takes as many lines as it needs.
        assertTrue(boundsOf(longest).run { bottom - top } > 88.dp)
    }

    private fun boundsOf(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun show(uiState: AlbumUiState) = composeRule.setContent {
        SparkTheme {
            AlbumScreen(
                albumId = 2,
                uiState = uiState,
                onBack = { backCount++ },
                onBackToAlbums = { backToAlbumsCount++ },
                onTrackClick = { clickedTracks += it },
                onFavoriteChange = { id, isFavorite -> favoriteChanges += id to isFavorite },
            )
        }
    }
}
