package fr.leboncoin.androidrecruitmenttestapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import fr.leboncoin.data.di.RepositoryModule
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.flowOf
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
    fun `the same album stays open when the activity is recreated`() {
        composeRule.onNodeWithText("title 2").performClick()
        composeRule.onNodeWithText("Details").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("title 2").assertIsDisplayed()
    }

    private class FakeAlbumRepository : AlbumRepository {
        private val albums = List(2) { index ->
            Album(id = index + 1, albumId = 1, title = "title ${index + 1}", imageUrl = "", thumbnailUrl = "")
        }
        var refreshCount = 0

        override fun observeAlbums() = flowOf(albums)

        override fun observeAlbum(id: Int) = flowOf(albums.find { it.id == id })

        override suspend fun refreshAlbums(): Result<Int> {
            refreshCount++
            return Result.success(albums.size)
        }
    }
}
