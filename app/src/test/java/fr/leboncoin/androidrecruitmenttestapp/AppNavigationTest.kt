package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import fr.leboncoin.data.di.RepositoryModule
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import fr.leboncoin.feature.albums.di.DispatcherModule
import fr.leboncoin.feature.albums.di.FilterDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@HiltAndroidTest
@UninstallModules(RepositoryModule::class, DispatcherModule::class)
@Config(application = HiltTestApplication::class, qualifiers = "w400dp-h800dp")
@RunWith(AndroidJUnit4::class)
class AppNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val fakeRepository = FakeAlbumRepository()

    @BindValue
    val repository: AlbumRepository = fakeRepository

    @BindValue
    val favoriteRepository: FavoriteRepository = FakeFavoriteRepository(fakeRepository.saved)

    private val favorites = favoriteRepository as FakeFavoriteRepository

    /** Compose waits for the main thread only, so the tracks are filtered there. */
    @BindValue
    @FilterDispatcher
    val filterDispatcher: CoroutineDispatcher = Dispatchers.Main

    @Test
    fun `the albums are checked again on return to the app after an hour, but not before`() {
        composeRule.waitForIdle()
        leaveAppFor(Duration.ofMinutes(59))
        assertEquals(1, fakeRepository.refreshCount)

        leaveAppFor(Duration.ofMinutes(1))
        assertEquals(2, fakeRepository.refreshCount)
    }

    /** The phone sleeps meanwhile, which stops most clocks. */
    private fun leaveAppFor(duration: Duration) {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        ShadowSystemClock.simulateDeepSleep(duration)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    @Test
    fun `an album opens its tracks, a track opens its details, and back returns step by step`() {
        ignoreDoubleTapTime()
        composeRule.onNodeWithText("Album #2").performClick()
        composeRule.onNodeWithText("title 51").assertIsDisplayed()
        composeRule.onNodeWithText("title 1").assertDoesNotExist()
        openTrack("title 52")

        back()
        composeRule.onNodeWithText("title 51").assertIsDisplayed()
        back()
        composeRule.onNodeWithText("Album #1").assertIsDisplayed()
        assertEquals(1, fakeRepository.refreshCount)
    }

    @Test
    fun `a favourite added in the details appears everywhere, and Undo brings it back`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        back()
        back()

        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        ignoreDoubleTapTime()
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        composeRule.onNodeWithText("No favourites yet").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("Undo").performClick()

        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun `Undo is not offered again after a visit to another screen`() {
        favorites.ids.value = setOf(1, 2)
        composeRule.onNodeWithText("Favourites").performClick()
        ignoreDoubleTapTime()
        composeRule.onNodeWithContentDescription("Favourite: title 1").performClick()
        composeRule.onNodeWithText("Undo").assertIsDisplayed()

        openTrack("title 2")
        back()

        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").assertDoesNotExist()
    }

    @Test
    fun `See all returns to the album the user came from, without opening it twice`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.onNodeWithContentDescription("title 3").performClick()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()
        ignoreDoubleTapTime()

        composeRule.onNodeWithText("See all").performClick()

        composeRule.onNodeWithText("50 tracks").assertIsDisplayed()
        back()
        composeRule.onNodeWithText("Favourites").assertIsDisplayed()
    }

    @Test
    fun `See all opens the album when the track was found by a search, and back returns to the results`() {
        composeRule.onNode(hasSetTextAction()).performTextInput("title 52")
        openTrack("title 52", useField = true)
        ignoreDoubleTapTime()

        composeRule.onNodeWithText("See all").performClick()

        composeRule.onNodeWithText("Album #2").assertIsDisplayed()
        composeRule.onNodeWithText("title 51").assertIsDisplayed()
        back()
        back()
        composeRule.onNode(hasSetTextAction()).assert(hasText("title 52"))
        composeRule.onNodeWithText("Album #2 · Track #52", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the selected tab, and the position in it, stay when the activity is recreated`() {
        favorites.ids.value = (1..50).toSet()
        composeRule.onNodeWithText("Favourites").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("Favourites").assertIsSelected()
        composeRule.onNodeWithText("title 31").assertIsDisplayed()
    }

    @Test
    fun `back from a track keeps the search and the position in its results`() {
        composeRule.onNode(hasSetTextAction()).performTextInput("title 1")
        // Finds 1, 10 to 19, 21, 31, 41, 51 and more.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(10)
        openTrack("title 19")
        back()

        composeRule.onNode(hasSetTextAction()).assert(hasText("title 1"))
        composeRule.onNodeWithText("title 19").assertIsDisplayed()
    }

    @Test
    fun `the search stays when the activity is recreated, and clearing it returns to the old position`() {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(60)
        composeRule.onNode(hasSetTextAction()).performTextInput("title 2")

        composeRule.activityRule.scenario.recreate()

        composeRule.onNode(hasSetTextAction()).assert(hasText("title 2"))
        composeRule.onNodeWithText("title 20").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNodeWithText("Album #61").assertIsDisplayed()
    }

    @Test
    fun `back returns to the same position in the albums and in the tracks`() {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(60)
        openAlbum(61)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(41)
        openTrack("title 3041")

        composeRule.activityRule.scenario.recreate()
        back()
        composeRule.onNodeWithText("title 3041").assertIsDisplayed()
        back()

        composeRule.onNodeWithText("Album #61").assertIsDisplayed()
    }

    @Test
    fun `a track opened from another one goes back to it, also after the activity is recreated`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.onNodeWithContentDescription("title 3").performClick()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()
        back()

        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }

    @Test
    fun `a double tap on an album does not act on the track that appears under the finger`() {
        ignoreDoubleTapTime()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Album #1").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithText("title 2").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithContentDescription("Favourite: title 3").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.autoAdvance = true

        assertEquals(emptySet<Int>(), favorites.ids.value)
        composeRule.onNodeWithText("50 tracks").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun `a double tap on a track opens one screen, not the track that appears under the finger`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("title 3").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(200)

        // Both screens are visible during the animation, and both show this track.
        val tracks = composeRule.onAllNodesWithContentDescription("title 5").fetchSemanticsNodes()
        assertEquals(2, tracks.size)
        composeRule.runOnUiThread { tracks.forEach { it.config[SemanticsActions.OnClick].action?.invoke() } }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 3").assertIsDisplayed()
        back()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }

    @Test
    fun `a second track can be opened before the opening animation ends`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("title 3").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(500)

        val tracks = composeRule.onAllNodesWithContentDescription("title 5").fetchSemanticsNodes()
        assertEquals("still in the animation", 2, tracks.size)
        composeRule.runOnUiThread { tracks.forEach { it.config[SemanticsActions.OnClick].action?.invoke() } }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 5").assertIsDisplayed()
    }

    @Test
    fun `back to albums skips the screens opened before`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.onNodeWithContentDescription("title 3").performClick()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()

        fakeRepository.saved.value = fakeRepository.saved.value.filter { it.id != 3 }
        composeRule.onNodeWithText("Back to albums").performClick()

        composeRule.onNodeWithText("Details").assertDoesNotExist()
        composeRule.onNodeWithText("Album #2").assertIsDisplayed()
    }

    @Test
    fun `the row of tracks keeps its position and still works after a rotation`() {
        openAlbum(1)
        openTrack("title 2")
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)

        RuntimeEnvironment.setQualifiers("w800dp-h400dp")
        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithContentDescription("title 32").assertIsDisplayed()
        ignoreDoubleTapTime()
        composeRule.onNodeWithContentDescription("title 32").performClick()
        composeRule.onNodeWithText("title 32").assertIsDisplayed()
    }

    @Test
    fun `tapping two albums at once opens only the first`() {
        ignoreDoubleTapTime()
        val second = composeRule.onNodeWithText("Album #2").fetchSemanticsNode()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("Album #1").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnUiThread { second.config[SemanticsActions.OnClick].action?.invoke() }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        back()
        composeRule.onNodeWithText("Album #2").assertIsDisplayed()
    }

    @Test
    fun `back works during the opening animation, and a second tap keeps the app open`() {
        ignoreDoubleTapTime()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Album #1").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(100)
        val back = composeRule.onNodeWithContentDescription("Back").fetchSemanticsNode()

        repeat(2) {
            composeRule.runOnUiThread { back.config[SemanticsActions.OnClick].action?.invoke() }
        }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 1").assertDoesNotExist()
        composeRule.onNodeWithText("Album #2").assertIsDisplayed()
    }

    private fun openAlbum(id: Int) {
        ignoreDoubleTapTime()
        composeRule.onNodeWithText("Album #$id").performClick()
        composeRule.onNodeWithText("50 tracks").assertIsDisplayed()
        ignoreDoubleTapTime()
    }

    /** With [useField], the search field shows the same text as the track. */
    private fun openTrack(title: String, useField: Boolean = false) {
        ignoreDoubleTapTime()
        if (useField) {
            composeRule.onNode(hasText(title) and !hasSetTextAction()).performClick()
        } else {
            composeRule.onNodeWithText(title).performClick()
        }
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        ignoreDoubleTapTime()
    }

    private fun back() = composeRule.onNodeWithContentDescription("Back").performClick()

    /** Screens ignore taps on tracks for a short time after they appear. */
    private fun ignoreDoubleTapTime() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500)
    }
}
