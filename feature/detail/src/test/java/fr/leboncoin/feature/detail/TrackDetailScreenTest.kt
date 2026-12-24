package fr.leboncoin.feature.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import com.adevinta.spark.SparkTheme
import fr.leboncoin.domain.model.Track
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

@OptIn(DelicateCoilApi::class)
@RunWith(AndroidJUnit4::class)
class TrackDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val track = Track(id = 7, albumId = 3, title = "title", imageUrl = "large", thumbnailUrl = "small")
    private val availableImages = mutableSetOf("large", "small")
    private var backCount = 0
    private var backToAlbumsCount = 0
    private val openedAlbums = mutableListOf<Int>()
    private val clickedTracks = mutableListOf<Track>()
    private val tracks = List(50) { track.copy(id = it + 1, title = "track ${it + 1}") }

    @Before
    fun setUp() = SingletonImageLoader.setUnsafe(
        ImageLoader.Builder(ApplicationProvider.getApplicationContext())
            .components {
                add(
                    Interceptor { chain ->
                        if (chain.request.data in availableImages) {
                            SuccessResult(ColorImage(), chain.request, DataSource.NETWORK)
                        } else {
                            ErrorResult(null, chain.request, IOException("offline"))
                        }
                    }
                )
            }
            .build()
    )

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `shows the title and the numbers`() {
        show(TrackDetailUiState.Content(track, isFavorite = false))

        composeRule.onNodeWithText("title").assertIsDisplayed()
        composeRule.onNodeWithText("Album #3").assertIsDisplayed()
        composeRule.onNodeWithText("Track #7").assertIsDisplayed()
        composeRule.onNodeWithText(IMAGE_ERROR).assertDoesNotExist()
    }

    @Test
    fun `keeps the small image when the large one fails`() {
        availableImages -= "large"

        show(TrackDetailUiState.Content(track, isFavorite = false))

        composeRule.onNodeWithText(IMAGE_ERROR).assertDoesNotExist()
    }

    @Test
    fun `announces that no image could be loaded and keeps the text`() {
        availableImages.clear()

        show(TrackDetailUiState.Content(track, isFavorite = false))

        composeRule.onNodeWithText(IMAGE_ERROR).assertIsDisplayed()
        composeRule.onNode(isPoliteLiveRegion).assertIsDisplayed()
        composeRule.onNodeWithText("title").assertIsDisplayed()
    }

    @Test
    fun `retry loads the image again`() {
        availableImages.clear()
        show(TrackDetailUiState.Content(track, isFavorite = false))
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithText(IMAGE_ERROR).assertIsDisplayed()

        availableImages += "large"
        composeRule.onNodeWithText("Retry").performClick()

        composeRule.onNodeWithText(IMAGE_ERROR).assertDoesNotExist()
    }

    @Test
    fun `loading is announced`() {
        show(TrackDetailUiState.Loading)

        composeRule.onNodeWithContentDescription("Loading track").assertIsDisplayed()
        composeRule.onNode(isPoliteLiveRegion).assertIsDisplayed()
    }

    @Test
    fun `an unknown track offers a way back`() {
        show(TrackDetailUiState.NotFound)

        composeRule.onNodeWithText("Track not found").assertIsDisplayed()
        composeRule.onNodeWithText("Back to albums").performClick()

        assertEquals(1, backToAlbumsCount)
    }

    @Test
    fun `the heart adds and removes the favourite`() {
        var isFavorite by mutableStateOf(false)
        composeRule.setContent {
            SparkTheme {
                TrackDetailScreen(
                    uiState = TrackDetailUiState.Content(track, isFavorite),
                    onBack = {},
                    onBackToAlbums = {},
                    onFavoriteChange = { isFavorite = it },
                    onTrackClick = {},
                    onAlbumClick = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Favourite: title").assertIsOff().performClick().assertIsOn()
        composeRule.onNodeWithContentDescription("Favourite: title").performClick().assertIsOff()
    }

    @Test
    fun `an unknown track has no heart`() {
        show(TrackDetailUiState.NotFound)

        composeRule.onNode(isToggleable()).assertDoesNotExist()
    }

    @Test
    fun `the back arrow goes back`() {
        show(TrackDetailUiState.Content(track, isFavorite = false))

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backCount)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `narrow screens put the text below the image`() {
        show(TrackDetailUiState.Content(track, isFavorite = false))

        val title = composeRule.onNodeWithText("title").getUnclippedBoundsInRoot()
        assertEquals(16.dp, title.left)
        assertTrue(title.top > 368.dp)
    }

    @Test
    @Config(qualifiers = "w600dp-h400dp")
    fun `wide screens put the text beside the image`() {
        show(TrackDetailUiState.Content(track, isFavorite = false))

        val title = composeRule.onNodeWithText("title").getUnclippedBoundsInRoot()
        assertTrue(title.left > 176.dp)
        assertTrue(title.top < 200.dp)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `the other tracks start at the next one, and open when they are tapped`() {
        showWithTracks(openId = 7)

        composeRule.onNodeWithText("More from this album").assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertEquals(16.dp, composeRule.onNodeWithContentDescription("track 8").getUnclippedBoundsInRoot().left)
        composeRule.onNodeWithContentDescription("track 7").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("track 8")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        composeRule.onNodeWithContentDescription("track 8").performClick()

        assertEquals(listOf(tracks[7]), clickedTracks)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `the row reaches every other track`() {
        showWithTracks(openId = 7)
        val row = composeRule.onNode(hasScrollToIndexAction())

        row.performScrollToIndex(0)
        composeRule.onNodeWithContentDescription("track 1").assertIsDisplayed()
        row.performScrollToIndex(48)
        composeRule.onNodeWithContentDescription("track 50").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `the last track has no next one, so the row starts at the first`() {
        showWithTracks(openId = 50)

        composeRule.onNodeWithContentDescription("track 1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `a track without its image can still be opened`() {
        availableImages.clear()
        showWithTracks(openId = 7)

        composeRule.onNodeWithContentDescription("track 8").performClick()

        assertEquals(listOf(tracks[7]), clickedTracks)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `each other track shows its number, and See all opens the album`() {
        showWithTracks(openId = 7)

        composeRule.onNodeWithContentDescription("track 8").assert(hasText("Track #8"))
        composeRule.onNodeWithText("See all").performClick()

        assertEquals(listOf(3), openedAlbums)
        assertEquals(emptyList<Track>(), clickedTracks)
    }

    @Test
    fun `an album with one track has no row`() {
        show(TrackDetailUiState.Content(track, isFavorite = false))

        composeRule.onNodeWithText("More from this album").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w600dp-h400dp")
    fun `wide screens put the other tracks beside the image`() {
        showWithTracks(openId = 7)

        val heading = composeRule.onNodeWithText("More from this album").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(composeRule.onNodeWithText("track 7").getUnclippedBoundsInRoot().left, heading.left)
    }

    private fun showWithTracks(openId: Int) {
        val (open, others) = tracks.partition { it.id == openId }
        show(TrackDetailUiState.Content(open.single(), isFavorite = false, otherTracks = others))
    }

    private val isPoliteLiveRegion =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun show(uiState: TrackDetailUiState) = composeRule.setContent {
        SparkTheme {
            TrackDetailScreen(
                uiState = uiState,
                onBack = { backCount++ },
                onBackToAlbums = { backToAlbumsCount++ },
                onFavoriteChange = {},
                onTrackClick = { clickedTracks += it },
                onAlbumClick = { openedAlbums += it },
            )
        }
    }

    private companion object {
        const val IMAGE_ERROR = "Couldn't load the image"
    }
}
