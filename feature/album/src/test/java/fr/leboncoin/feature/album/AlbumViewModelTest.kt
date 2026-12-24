package fr.leboncoin.feature.album

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs with Robolectric because reading the navigation route needs Android's Bundle. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AlbumViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val favorites = FakeFavoriteRepository()
    private val repository = FakeAlbumRepository(listOf(track(1, albumId = 1), track(51), track(52)))

    @Test
    fun `shows loading until the tracks are read`() = runTest {
        assertEquals(AlbumUiState.Loading, viewModel(albumId = 2).uiState.value)
    }

    @Test
    fun `shows the tracks of the album from the route`() = runTest {
        val viewModel = observedViewModel(albumId = 2)

        assertEquals(2, viewModel.albumId)
        assertEquals(AlbumUiState.Content(listOf(track(51), track(52)), emptySet()), viewModel.uiState.value)
    }

    @Test
    fun `shows not found for an unknown album, and when an update removes it`() = runTest {
        assertEquals(AlbumUiState.NotFound, observedViewModel(albumId = 3).uiState.value)

        val viewModel = observedViewModel(albumId = 2)
        repository.saved.value = emptyList()
        assertEquals(AlbumUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `adds and removes favourites`() = runTest {
        val viewModel = observedViewModel(albumId = 2)

        viewModel.setFavorite(51, isFavorite = true)
        assertEquals(setOf(51), viewModel.favoriteIds())

        viewModel.setFavorite(51, isFavorite = false)
        assertEquals(emptySet<Int>(), viewModel.favoriteIds())
    }

    @Test
    fun `a favourite changed during a long visit to a track is already up to date on return`() = runTest {
        val viewModel = viewModel(albumId = 2)
        val screen = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        screen.cancel()
        advanceTimeBy(60_000)

        favorites.ids.value = setOf(52)
        runCurrent()

        assertEquals(setOf(52), viewModel.favoriteIds())
    }

    private fun AlbumViewModel.favoriteIds() = (uiState.value as AlbumUiState.Content).favoriteIds

    private fun viewModel(albumId: Int) =
        AlbumViewModel(SavedStateHandle(mapOf("id" to albumId)), repository, favorites)

    private fun TestScope.observedViewModel(albumId: Int) = viewModel(albumId).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun track(id: Int, albumId: Int = 2) =
        Track(id = id, albumId = albumId, title = "title", imageUrl = "large", thumbnailUrl = "small")

    private class FakeAlbumRepository(tracks: List<Track>) : AlbumRepository {
        val saved = MutableStateFlow(tracks)

        override fun observeAlbums() = throw NotImplementedError("The album does not read the others")

        override fun observeTracks() = throw NotImplementedError("The album does not read the others")

        override fun observeTracks(albumId: Int) =
            saved.map { tracks -> tracks.filter { it.albumId == albumId } }

        override fun observeTrack(id: Int) = throw NotImplementedError("The album does not read one track")

        override suspend fun refreshAlbums() = throw NotImplementedError("The album never refreshes")
    }
}
