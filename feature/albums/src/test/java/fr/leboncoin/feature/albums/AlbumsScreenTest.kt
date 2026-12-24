package fr.leboncoin.feature.albums

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.adevinta.spark.SparkTheme
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h800dp")
class AlbumsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val albums = List(100) { Album(id = it + 1, trackCount = 50, coverUrl = "") }
    private val tracks = List(50) { index ->
        Track(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
    }

    private var albumsState by mutableStateOf(AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false)))
    private var favoritesState by mutableStateOf(FavoritesUiState(emptyList()))
    private var refreshCount = 0
    private var undoCount = 0
    private var expiredCount = 0
    private val clickedAlbums = mutableListOf<Album>()
    private val clickedTracks = mutableListOf<Track>()
    private val favoriteChanges = mutableListOf<Pair<Int, Boolean>>()
    private val removedFavorites = mutableListOf<Int>()
    private val queries = mutableListOf<String>()

    @Test
    fun `shows every album, and opens the one that is tapped`() {
        show()
        ignoreDoubleTapTime()

        composeRule.onNodeWithText("Album #2")
            .assert(hasText("50 tracks"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        grid().performScrollToIndex(99)
        composeRule.onNodeWithText("Album #100").assertIsDisplayed()

        assertEquals(listOf(albums[1]), clickedAlbums)
    }

    @Test
    fun `there is no refresh button, and pulling down refreshes`() {
        show()
        composeRule.onNodeWithContentDescription("Refresh albums").assertDoesNotExist()

        grid().performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertEquals(1, refreshCount)
    }

    @Test
    fun `pulling down also refreshes an error, and few results`() {
        albumsState = AlbumsUiState(AlbumsContent.Error)
        show()
        composeRule.onNodeWithText("Couldn't load albums").performTouchInput { swipeDown(endY = 2_000f) }
        composeRule.waitForIdle()
        assertEquals(1, refreshCount)

        showResults(tracks.take(1))
        grid().performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        assertEquals(2, refreshCount)
    }

    @Test
    fun `the running update is announced, and its indicator is silent otherwise`() {
        show()
        composeRule.onNodeWithContentDescription("Updating albums").assertDoesNotExist()

        albumsState = albumsState.copy(isRefreshing = true)

        composeRule.onNodeWithContentDescription("Updating albums").assert(isPoliteLiveRegion)
        composeRule.onNodeWithText("Album #1").assertIsDisplayed()
    }

    @Test
    fun `screen readers can refresh from the Albums tab`() {
        show()

        val action = composeRule.onNodeWithText("Albums").fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].single()
        assertEquals("Refresh albums", action.label)
        composeRule.runOnUiThread { action.action() }

        assertEquals(1, refreshCount)
    }

    @Test
    fun `the tabs are large enough to tap, and say which one is selected`() {
        show()
        composeRule.onNodeWithText("Albums").assertIsSelected()
        assertTrue(boundsOf("Albums").run { bottom - top } >= 48.dp)

        composeRule.onNodeWithText("Favourites").assertIsNotSelected().performClick()

        composeRule.onNodeWithText("Favourites").assertIsSelected()
        composeRule.onNodeWithText("Album #1").assertDoesNotExist()
    }

    @Test
    fun `each tab keeps its position, and the search text stays`() {
        favoritesState = FavoritesUiState(tracks)
        show()
        grid().performScrollToIndex(60)

        composeRule.onNodeWithText("Favourites").performClick()
        grid().performScrollToIndex(30)
        composeRule.onNodeWithText("Albums").performClick()
        composeRule.onNodeWithText("Album #61").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("abc")

        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNodeWithText("title 31").assertIsDisplayed()
        composeRule.onNodeWithText("Albums").performClick()
        composeRule.onNode(hasSetTextAction()).assert(hasText("abc"))
    }

    @Test
    fun `without favourites, the tab leads back to the albums`() {
        show()
        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNodeWithText("No favourites yet").assertIsDisplayed()

        composeRule.onNodeWithText("Browse albums").performClick()

        composeRule.onNodeWithText("Album #1").assertIsDisplayed()
    }

    @Test
    fun `the favourites are never called empty before they are read`() {
        favoritesState = FavoritesUiState(tracks = null)
        show()

        composeRule.onNodeWithText("Favourites").performClick()

        composeRule.onNodeWithText("No favourites yet").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Loading favourites").assertIsDisplayed().assert(isPoliteLiveRegion)
    }

    @Test
    fun `a favourite opens, and its heart removes it`() {
        favoritesState = FavoritesUiState(tracks)
        show()
        composeRule.onNodeWithText("Favourites").performClick()

        ignoreDoubleTapTime()
        composeRule.onNodeWithText("title 2").assert(hasText("Album #1 · Track #2")).performClick()
        composeRule.onNodeWithContentDescription("Favourite: title 1").assertIsOn().performClick()

        assertEquals(listOf(tracks[1]), clickedTracks)
        assertEquals(listOf(1), removedFavorites)
    }

    @Test
    fun `the restored favourite is visible, even above the first one on the screen`() {
        favoritesState = FavoritesUiState(tracks)
        show()
        composeRule.onNodeWithText("Favourites").performClick()
        grid().performScrollToIndex(10)

        favoritesState = FavoritesUiState(tracks - tracks[10], removedId = 11)
        composeRule.onNodeWithText("title 12").assertIsDisplayed()
        favoritesState = FavoritesUiState(tracks)

        composeRule.onNodeWithText("title 11").assertIsDisplayed()
    }

    @Test
    fun `a double tap on a heart does not remove the favourite that moves under the finger`() {
        favoritesState = FavoritesUiState(tracks)
        show()
        composeRule.onNodeWithText("Favourites").performClick()
        ignoreDoubleTapTime()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("Favourite: title 1").performClick()
        favoritesState = FavoritesUiState(tracks.drop(1), removedId = 1)
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        assertEquals(listOf(1), removedFavorites)

        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        assertEquals(listOf(1, 2), removedFavorites)
    }

    @Test
    fun `a double tap on Browse albums does not open an album`() {
        show()
        composeRule.onNodeWithText("Favourites").performClick()

        assertSecondTapIsIgnored { composeRule.onNodeWithText("Browse albums").performClick() }
    }

    @Test
    fun `a double tap on Clear search does not open an album`() {
        show()
        showResults(emptyList(), query = "xyz")

        assertSecondTapIsIgnored {
            composeRule.onNodeWithText("Clear search").performClick()
            albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false))
        }
    }

    @Test
    fun `a double tap on Undo does not open the album behind the message`() {
        favoritesState = FavoritesUiState(emptyList(), removedId = 1)
        show()

        assertSecondTapIsIgnored {
            composeRule.onNodeWithText("Undo").performClick()
            favoritesState = FavoritesUiState(tracks.take(1))
        }
    }

    @Test
    fun `a double tap on Try again does not open an album`() {
        albumsState = AlbumsUiState(AlbumsContent.Error)
        show()

        assertSecondTapIsIgnored {
            composeRule.onNodeWithText("Try again").performClick()
            albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false))
        }
    }

    @Test
    fun `a double tap on Retry does not open the album that moves under the finger`() {
        albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = true))
        show()

        assertSecondTapIsIgnored {
            composeRule.onNodeWithText("Retry").performClick()
            albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false))
        }
    }

    /** [firstTap] brings an album under the finger. */
    private fun assertSecondTapIsIgnored(firstTap: () -> Unit) {
        ignoreDoubleTapTime()
        composeRule.mainClock.autoAdvance = false

        firstTap()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Album #1").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(emptyList<Album>(), clickedAlbums)

        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithText("Album #1").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(albums[0]), clickedAlbums)
    }

    /** The same process keeps enum hashes, so only a device proves the return after a real process death. */
    @Test
    fun `the search text returns when the albums are read again after a restore`() {
        val restoration = StateRestorationTester(composeRule)
        // A new process shows the loading state first.
        var isNewProcess by mutableStateOf(false)
        restoration.setContent {
            val isLoading = remember { isNewProcess } && isNewProcess
            TestScreen(if (isLoading) AlbumsUiState(AlbumsContent.Loading) else albumsState)
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("title 1")
        composeRule.waitForIdle()

        isNewProcess = true
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        isNewProcess = false

        composeRule.onNode(hasSetTextAction()).assert(hasText("title 1"))
    }

    @Test
    fun `undo stays available on the other tab`() {
        favoritesState = FavoritesUiState(tracks, removedId = 99)
        show()
        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNodeWithText("Removed from favourites").assertIsDisplayed()
        composeRule.onNodeWithText("Albums").performClick()

        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(1, undoCount)
        assertEquals(0, expiredCount)
    }

    @Test
    fun `undo disappears after ten seconds`() {
        composeRule.mainClock.autoAdvance = false
        favoritesState = FavoritesUiState(tracks, removedId = 99)
        show()
        composeRule.mainClock.advanceTimeBy(9_000)
        composeRule.onNodeWithText("Undo").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(2_000)

        assertEquals(1, expiredCount)
        assertEquals(0, undoCount)
    }

    @Test
    fun `the results replace the albums, with their number`() {
        show()
        showResults(tracks, favoriteIds = setOf(1))
        ignoreDoubleTapTime()

        composeRule.onNodeWithText("Album #1").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("50 tracks").assertIsDisplayed().assert(isPoliteLiveRegion)
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithContentDescription("Favourite: title 1").assertIsOn().performClick()
        // Two hearts in a row both count, although the first one changed the other tab.
        favoritesState = FavoritesUiState(tracks.take(3))
        composeRule.onNodeWithContentDescription("Favourite: title 2").assertIsOff().performClick()

        assertEquals(listOf(tracks[1]), clickedTracks)
        assertEquals(listOf(1 to false, 2 to true), favoriteChanges)
    }

    @Test
    fun `typed text is reported, and stays in the field while the results are on their way`() {
        // The state does not follow the text here, as if the results were very slow.
        show()

        val field = composeRule.onNodeWithContentDescription("Search tracks")
        "qui est".forEach { field.performTextInput(it.toString()) }

        field.assert(hasText("qui est"))
        assertEquals("qui est", queries.last())
    }

    @Test
    fun `the search can be cleared with the button or with back`() {
        show()
        composeRule.onNode(hasSetTextAction()).performTextInput("title")
        composeRule.onNodeWithContentDescription("Clear search")
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()
        composeRule.onNodeWithContentDescription("Clear search").assertDoesNotExist()
        assertEquals("", queries.last())

        composeRule.onNode(hasSetTextAction()).performTextInput("title")
        composeRule.waitForIdle()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals("", queries.last())
        assertFalse(composeRule.activity.isFinishing)
    }

    @Test
    fun `a very long text is not accepted`() {
        show()
        composeRule.onNode(hasSetTextAction()).performTextInput("title")

        composeRule.onNode(hasSetTextAction()).performTextInput("x".repeat(10_000))

        assertEquals("title", queries.last())
    }

    @Test
    fun `the search key closes the keyboard`() {
        var isKeyboardOpen = true
        val keyboard = object : SoftwareKeyboardController {
            override fun show() = Unit
            override fun hide() {
                isKeyboardOpen = false
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                SparkTheme { SearchField(rememberTextFieldState()) }
            }
        }

        composeRule.onNode(hasSetTextAction()).performClick().performImeAction()

        assertFalse(isKeyboardOpen)
    }

    @Test
    fun `a search without results names the text and can be cleared`() {
        show()
        composeRule.onNode(hasSetTextAction()).performTextInput("xyz")
        showResults(emptyList(), query = "xyz")

        composeRule.onNodeWithText("No results for “xyz”").assertIsDisplayed()
        composeRule.onNodeWithText("Clear search").performClick()

        composeRule.waitForIdle()
        assertEquals("", queries.last())
    }

    @Test
    fun `each search starts from the top, and clearing it returns to the same position`() {
        show()
        grid().performScrollToIndex(60)

        showResults(tracks, query = "t")
        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        grid().performScrollToIndex(20)
        showResults(tracks, query = "ti")
        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false))

        composeRule.onNodeWithText("Album #61").assertIsDisplayed()
    }

    @Test
    fun `a failed update keeps the albums, is announced and offers a retry`() {
        albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = true))
        show()

        composeRule.onNodeWithText("Album #1").assertIsDisplayed()
        composeRule.onNode(isPoliteLiveRegion and hasAnyDescendant(hasText("Couldn't update. Showing saved albums.")))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(1, refreshCount)
    }

    @Test
    fun `an error and an empty feed offer to try again, without a search field`() {
        albumsState = AlbumsUiState(AlbumsContent.Error)
        show()
        composeRule.onNodeWithText("Couldn't load albums").assertIsDisplayed().assert(isPoliteLiveRegion)
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        composeRule.onNodeWithText("Try again").performClick()

        albumsState = AlbumsUiState(AlbumsContent.Empty)
        composeRule.onNodeWithText("No albums yet").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(2, refreshCount)
    }

    @Test
    fun `loading is announced`() {
        albumsState = AlbumsUiState(AlbumsContent.Loading)
        show()

        composeRule.onNodeWithContentDescription("Loading albums").assertIsDisplayed().assert(isPoliteLiveRegion)
    }

    @Test
    fun `phones use two columns and a margin of 16 dp`() {
        show()

        assertEquals(2, columns())
        assertEquals(16.dp, boundsOf("Album #1").left)
    }

    @Test
    @Config(qualifiers = "w720dp-h1000dp")
    fun `medium screens use three columns and a margin of 32 dp`() {
        show()

        assertEquals(3, columns())
        assertEquals(32.dp, boundsOf("Album #1").left)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp")
    fun `wide screens use five columns and a margin of 64 dp, and results use two`() {
        show()
        assertEquals(5, columns())
        assertEquals(64.dp, boundsOf("Album #1").left)

        showResults(tracks)
        assertEquals(boundsOf("title 1").top, boundsOf("title 2").top)
    }

    private fun columns() = albums.take(8).count { album ->
        val name = "Album #${album.id}"
        val isComposed = composeRule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()
        isComposed && boundsOf(name).top == boundsOf("Album #1").top
    }

    private fun boundsOf(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun grid() = composeRule.onNode(hasScrollToIndexAction())

    private val isPoliteLiveRegion =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun showResults(tracks: List<Track>, query: String = "title", favoriteIds: Set<Int> = emptySet()) {
        val search = SearchResults(query, tracks, favoriteIds)
        albumsState = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed = false, search = search))
    }

    private fun ignoreDoubleTapTime() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500)
    }

    private fun show() = composeRule.setContent { TestScreen() }

    @Composable
    private fun TestScreen(albums: AlbumsUiState = albumsState) {
        SparkTheme {
            AlbumsScreen(
                albums = albums,
                favorites = favoritesState,
                onAlbumClick = { clickedAlbums += it },
                onTrackClick = { clickedTracks += it },
                onRefresh = { refreshCount++ },
                onQueryChange = { queries += it },
                onFavoriteChange = { id, isFavorite -> favoriteChanges += id to isFavorite },
                onRemoveFavorite = { removedFavorites += it },
                onUndoRemove = { undoCount++ },
                onUndoExpired = { expiredCount++ },
            )
        }
    }
}
