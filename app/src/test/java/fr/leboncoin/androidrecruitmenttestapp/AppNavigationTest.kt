package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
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

@HiltAndroidTest
@UninstallModules(RepositoryModule::class, DispatcherModule::class)
@Config(application = HiltTestApplication::class)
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
    val favorites: FavoriteRepository = FakeFavoriteRepository()

    /** Compose waits for the main thread only, so the list is filtered there. */
    @BindValue
    @FilterDispatcher
    val filterDispatcher: CoroutineDispatcher = Dispatchers.Main

    @Test
    fun `a favourite added in the details appears in the filtered list`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithContentDescription("Favourite: title 2").assertIsOn()
        composeRule.onNodeWithText("Favourites").performClick()

        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("title 1").assertDoesNotExist()
    }

    @Test
    fun `an album opens its own details, and back returns to the list`() {
        composeRule.onNodeWithText("title 2").performClick()

        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("title 1").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
        assertEquals(1, fakeRepository.refreshCount)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `a track opened from another one goes back to it, also after the activity is recreated`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithContentDescription("title 3").performClick()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `a double tap on a track opens one screen, not the track that appears under the finger`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("title 3").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(200)

        // Both screens are visible during the animation, and both show this track.
        val tracks = composeRule.onAllNodesWithContentDescription("title 5").fetchSemanticsNodes()
        assertEquals(2, tracks.size)
        composeRule.runOnUiThread { tracks.forEach { it.config[SemanticsActions.OnClick].action?.invoke() } }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 3").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `a second track can be opened before the opening animation ends`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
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
    @Config(qualifiers = "w400dp-h800dp")
    fun `back to albums skips the tracks opened before`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithContentDescription("title 3").performClick()
        composeRule.onNodeWithText("title 3").assertIsDisplayed()

        fakeRepository.saved.value = fakeRepository.saved.value.filter { it.id != 3 }
        composeRule.onNodeWithText("Back to albums").performClick()

        composeRule.onNodeWithText("Details").assertDoesNotExist()
        composeRule.onNodeWithText("title 1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `the row of tracks keeps its position and still works after a rotation`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)

        RuntimeEnvironment.setQualifiers("w800dp-h400dp")
        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithContentDescription("title 32").assertIsDisplayed()
        // Tracks ignore taps for a short time after the screen appears.
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onNodeWithContentDescription("title 32").performClick()
        composeRule.onNodeWithText("title 32").assertIsDisplayed()
    }

    @Test
    fun `the filter stays on when the activity is recreated`() {
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        composeRule.onNodeWithText("Favourites").performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("title 1").assertDoesNotExist()
    }

    @Test
    fun `back from the details keeps the search and the position in its results`() {
        composeRule.onNode(hasSetTextAction()).performTextInput("title 1")
        // Finds 1, 10 to 19, 21, 31 and 41.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(10)
        composeRule.onNodeWithText("title 19").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNode(hasSetTextAction()).assert(hasText("title 1"))
        composeRule.onNodeWithText("title 19").assertIsDisplayed()
    }

    @Test
    fun `the search stays when the activity is recreated, and clearing it returns to the old position`() {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        composeRule.onNode(hasSetTextAction()).performTextInput("title 2")

        composeRule.activityRule.scenario.recreate()

        composeRule.onNode(hasSetTextAction()).assert(hasText("title 2"))
        composeRule.onNodeWithContentDescription("14 albums").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.onNodeWithText("title 31").assertIsDisplayed()
    }

    @Test
    fun `the same album stays open when the activity is recreated`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }

    @Test
    fun `back returns to the same position in the list`() {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        composeRule.onNodeWithText("title 31").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("title 31").assertIsDisplayed()
    }

    @Test
    fun `tapping two albums at once opens only the first`() {
        val second = composeRule.onNodeWithText("title 2").fetchSemanticsNode()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("title 1").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnUiThread { second.config[SemanticsActions.OnClick].action?.invoke() }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun `back works during the opening animation, and a second tap keeps the list open`() {
        composeRule.onNodeWithText("title 1").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("title 1").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(100)
        val back = composeRule.onNodeWithContentDescription("Back").fetchSemanticsNode()

        repeat(2) {
            composeRule.runOnUiThread { back.config[SemanticsActions.OnClick].action?.invoke() }
        }
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("Details").assertDoesNotExist()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }
}
