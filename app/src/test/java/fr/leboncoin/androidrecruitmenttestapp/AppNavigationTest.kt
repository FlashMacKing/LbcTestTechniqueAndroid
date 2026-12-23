package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import fr.leboncoin.data.di.RepositoryModule
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@HiltAndroidTest
@UninstallModules(RepositoryModule::class)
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
    fun `the filter stays on when the activity is recreated`() {
        composeRule.onNodeWithContentDescription("Favourite: title 2").performClick()
        composeRule.onNodeWithText("Favourites").performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("title 2").assertIsDisplayed()
        composeRule.onNodeWithText("title 1").assertDoesNotExist()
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
