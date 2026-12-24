package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
class TrackDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val favorites = FakeFavoriteRepository()
    private val repository = FakeAlbumRepository(listOf(track(1).copy(albumId = 9), track(2)))

    @Test
    fun `shows loading until the track is read`() = runTest {
        val viewModel = TrackDetailViewModel(SavedStateHandle(mapOf("id" to 2)), repository, favorites)

        assertEquals(TrackDetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `shows the track from the route`() = runTest {
        assertEquals(TrackDetailUiState.Content(track(2), isFavorite = false), observedViewModel(id = 2).uiState.value)
    }

    @Test
    fun `shows not found for an unknown track`() = runTest {
        assertEquals(TrackDetailUiState.NotFound, observedViewModel(id = 3).uiState.value)
    }

    @Test
    fun `follows changes to the track`() = runTest {
        val viewModel = observedViewModel(id = 2)

        repository.saved.value = listOf(track(2, title = "new"))
        assertEquals(TrackDetailUiState.Content(track(2, title = "new"), isFavorite = false), viewModel.uiState.value)

        repository.saved.value = emptyList()
        assertEquals(TrackDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `adds and removes the favourite`() = runTest {
        favorites.ids.value = setOf(1)
        val viewModel = observedViewModel(id = 2)

        viewModel.setFavorite(true)
        assertEquals(TrackDetailUiState.Content(track(2), isFavorite = true), viewModel.uiState.value)
        assertEquals(setOf(1, 2), favorites.ids.value)

        viewModel.setFavorite(false)
        assertEquals(TrackDetailUiState.Content(track(2), isFavorite = false), viewModel.uiState.value)
    }

    @Test
    fun `shows the other tracks of the same album`() = runTest {
        repository.saved.value = listOf(track(1), track(2), track(3), track(4).copy(albumId = 2))
        val viewModel = observedViewModel(id = 2)
        assertEquals(listOf(track(1), track(3)), viewModel.otherTracks())

        repository.saved.value = listOf(track(2), track(3, title = "new"))
        assertEquals(listOf(track(3, title = "new")), viewModel.otherTracks())
    }

    @Test
    fun `a favourite changed during a long visit to another track is already up to date on return`() = runTest {
        val viewModel = TrackDetailViewModel(SavedStateHandle(mapOf("id" to 2)), repository, favorites)
        val screen = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        screen.cancel()
        advanceTimeBy(60_000)

        favorites.ids.value = setOf(2)
        runCurrent()

        assertEquals(TrackDetailUiState.Content(track(2), isFavorite = true), viewModel.uiState.value)
    }

    private fun TrackDetailViewModel.otherTracks() = (uiState.value as TrackDetailUiState.Content).otherTracks

    private fun TestScope.observedViewModel(id: Int) =
        TrackDetailViewModel(SavedStateHandle(mapOf("id" to id)), repository, favorites).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }

    private fun track(id: Int, title: String = "title") =
        Track(id = id, albumId = 1, title = title, imageUrl = "large", thumbnailUrl = "small")

    private class FakeAlbumRepository(tracks: List<Track>) : AlbumRepository {
        val saved = MutableStateFlow(tracks)

        override fun observeAlbums() = throw NotImplementedError("Not used yet")

        override fun observeTracks() = saved

        override fun observeTrack(id: Int): Flow<Track?> = saved.map { tracks -> tracks.find { it.id == id } }

        override fun observeTracks(albumId: Int): Flow<List<Track>> =
            saved.map { tracks -> tracks.filter { it.albumId == albumId } }

        override suspend fun refreshAlbums() = throw NotImplementedError("The detail screen never refreshes")
    }
}
