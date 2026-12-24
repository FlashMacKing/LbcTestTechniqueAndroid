package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.leboncoin.domain.model.Album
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
class AlbumDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val favorites = FakeFavoriteRepository()
    private val repository = FakeAlbumRepository(listOf(album(1).copy(albumId = 9), album(2)))

    @Test
    fun `shows loading until the album is read`() = runTest {
        val viewModel = AlbumDetailViewModel(SavedStateHandle(mapOf("id" to 2)), repository, favorites)

        assertEquals(AlbumDetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `shows the album from the route`() = runTest {
        assertEquals(AlbumDetailUiState.Content(album(2), isFavorite = false), observedViewModel(id = 2).uiState.value)
    }

    @Test
    fun `shows not found for an unknown album`() = runTest {
        assertEquals(AlbumDetailUiState.NotFound, observedViewModel(id = 3).uiState.value)
    }

    @Test
    fun `follows changes to the album`() = runTest {
        val viewModel = observedViewModel(id = 2)

        repository.saved.value = listOf(album(2, title = "new"))
        assertEquals(AlbumDetailUiState.Content(album(2, title = "new"), isFavorite = false), viewModel.uiState.value)

        repository.saved.value = emptyList()
        assertEquals(AlbumDetailUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `adds and removes the favourite`() = runTest {
        favorites.ids.value = setOf(1)
        val viewModel = observedViewModel(id = 2)

        viewModel.setFavorite(true)
        assertEquals(AlbumDetailUiState.Content(album(2), isFavorite = true), viewModel.uiState.value)
        assertEquals(setOf(1, 2), favorites.ids.value)

        viewModel.setFavorite(false)
        assertEquals(AlbumDetailUiState.Content(album(2), isFavorite = false), viewModel.uiState.value)
    }

    @Test
    fun `shows the other tracks of the same album`() = runTest {
        repository.saved.value = listOf(album(1), album(2), album(3), album(4).copy(albumId = 2))
        val viewModel = observedViewModel(id = 2)
        assertEquals(listOf(album(1), album(3)), viewModel.otherTracks())

        repository.saved.value = listOf(album(2), album(3, title = "new"))
        assertEquals(listOf(album(3, title = "new")), viewModel.otherTracks())
    }

    @Test
    fun `a favourite changed during a long visit to another track is already up to date on return`() = runTest {
        val viewModel = AlbumDetailViewModel(SavedStateHandle(mapOf("id" to 2)), repository, favorites)
        val screen = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        screen.cancel()
        advanceTimeBy(60_000)

        favorites.ids.value = setOf(2)
        runCurrent()

        assertEquals(AlbumDetailUiState.Content(album(2), isFavorite = true), viewModel.uiState.value)
    }

    private fun AlbumDetailViewModel.otherTracks() = (uiState.value as AlbumDetailUiState.Content).otherTracks

    private fun TestScope.observedViewModel(id: Int) =
        AlbumDetailViewModel(SavedStateHandle(mapOf("id" to id)), repository, favorites).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }

    private fun album(id: Int, title: String = "title") =
        Album(id = id, albumId = 1, title = title, imageUrl = "large", thumbnailUrl = "small")

    private class FakeAlbumRepository(albums: List<Album>) : AlbumRepository {
        val saved = MutableStateFlow(albums)

        override fun observeAlbums() = saved

        override fun observeAlbum(id: Int): Flow<Album?> = saved.map { albums -> albums.find { it.id == id } }

        override fun observeTracks(albumId: Int): Flow<List<Album>> =
            saved.map { albums -> albums.filter { it.albumId == albumId } }

        override suspend fun refreshAlbums() = throw NotImplementedError("The detail screen never refreshes")
    }
}
