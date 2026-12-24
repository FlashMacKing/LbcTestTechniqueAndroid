package fr.leboncoin.feature.albums

import androidx.lifecycle.SavedStateHandle
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAlbumRepository()
    private val favorites = FakeFavoriteRepository()
    private val savedState = SavedStateHandle()
    private val albums = listOf(
        Track(id = 1, albumId = 1, title = "t", imageUrl = "u", thumbnailUrl = "tu")
    )

    @Test
    fun `shows loading and a running refresh before the database answers`() = runTest {
        repository.saved.value = albums

        val viewModel = AlbumsViewModel(repository, favorites, savedState, Dispatchers.Main)

        assertEquals(AlbumsUiState(AlbumsContent.Loading, isRefreshing = true), viewModel.uiState.value)
    }

    @Test
    fun `shows loading while nothing is saved`() = runTest {
        val viewModel = observedViewModel()

        assertEquals(AlbumsUiState(AlbumsContent.Loading, isRefreshing = true), viewModel.uiState.value)
    }

    @Test
    fun `shows albums once they are loaded`() = runTest {
        val viewModel = observedViewModel()

        repository.succeed(albums)

        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `shows saved albums while they are updated`() = runTest {
        repository.saved.value = albums

        val viewModel = observedViewModel()

        assertEquals(loaded(updateFailed = false).copy(isRefreshing = true), viewModel.uiState.value)
    }

    @Test
    fun `keeps saved albums and reports a failed update`() = runTest {
        repository.saved.value = albums
        val viewModel = observedViewModel()

        repository.fail()

        assertEquals(loaded(updateFailed = true), viewModel.uiState.value)
    }

    @Test
    fun `keeps the notice during a retry and removes it after a success`() = runTest {
        repository.saved.value = albums
        val viewModel = observedViewModel()
        repository.fail()

        viewModel.refresh()
        assertEquals(loaded(updateFailed = true).copy(isRefreshing = true), viewModel.uiState.value)

        repository.succeed(albums)
        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `shows an error when nothing is saved and the load fails`() = runTest {
        val viewModel = observedViewModel()

        repository.fail()

        assertEquals(AlbumsUiState(AlbumsContent.Error), viewModel.uiState.value)
    }

    @Test
    fun `shows loading again when the user retries after an error`() = runTest {
        val viewModel = observedViewModel()
        repository.fail()

        viewModel.refresh()

        assertEquals(AlbumsUiState(AlbumsContent.Loading, isRefreshing = true), viewModel.uiState.value)
    }

    @Test
    fun `shows empty when the feed has no albums`() = runTest {
        val viewModel = observedViewModel()

        repository.succeed(emptyList())

        assertEquals(AlbumsUiState(AlbumsContent.Empty), viewModel.uiState.value)
    }

    @Test
    fun `never shows empty while received albums are still being saved`() = runTest {
        val viewModel = observedViewModel()

        repository.pending.complete(Result.success(1))

        assertEquals(AlbumsUiState(AlbumsContent.Loading), viewModel.uiState.value)
    }

    @Test
    fun `ignores a refresh while another one is running`() = runTest {
        val viewModel = observedViewModel()

        viewModel.refresh()
        viewModel.refresh()

        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `marks and unmarks favourites`() = runTest {
        repository.saved.value = albums
        val viewModel = observedViewModel()
        repository.succeed(albums)

        viewModel.setFavorite(1, isFavorite = true)
        assertEquals(setOf(1), viewModel.shownAlbums().favoriteIds)

        viewModel.setFavorite(1, isFavorite = false)
        assertEquals(emptySet<Int>(), viewModel.shownAlbums().favoriteIds)
    }

    @Test
    fun `the filter shows only favourites, and follows their changes`() = runTest {
        val second = albums.first().copy(id = 2)
        repository.saved.value = albums + second
        favorites.ids.value = setOf(2, 99)
        val viewModel = observedViewModel()
        assertEquals(albums + second, viewModel.shownAlbums().albums)

        viewModel.setOnlyFavorites(true)
        assertEquals(listOf(second), viewModel.shownAlbums().albums)

        viewModel.setFavorite(2, isFavorite = false)
        assertEquals(emptyList<Track>(), viewModel.shownAlbums().albums)

        viewModel.setOnlyFavorites(false)
        assertEquals(albums + second, viewModel.shownAlbums().albums)
    }

    @Test
    fun `the filter is restored after process death`() = runTest {
        repository.saved.value = albums
        observedViewModel().setOnlyFavorites(true)

        val restored = observedViewModel()

        assertEquals(true, restored.shownAlbums().onlyFavorites)
    }

    @Test
    fun `a search finds the titles that contain every word, in any order and case`() = runTest {
        val titles = listOf("qui est esse", "est quidem", "esse", "QUI non EST")
        repository.saved.value = titles.mapIndexed { index, title -> albums.first().copy(id = index, title = title) }
        val viewModel = observedViewModel()

        viewModel.setQuery("  est   Qui ")
        assertEquals(listOf("qui est esse", "est quidem", "QUI non EST"), viewModel.shownTitles())
        assertEquals("  est   Qui ", viewModel.shownAlbums().query)

        viewModel.setQuery("missing")
        assertEquals(emptyList<String>(), viewModel.shownTitles())

        viewModel.setQuery(" \t ")
        assertEquals(titles, viewModel.shownTitles())
    }

    @Test
    fun `a search looks only at favourites when the filter is on`() = runTest {
        val second = albums.first().copy(id = 2)
        val third = albums.first().copy(id = 3, title = "a b")
        repository.saved.value = albums + second + third
        favorites.ids.value = setOf(2, 3)
        val viewModel = observedViewModel()

        viewModel.setQuery("t")
        viewModel.setOnlyFavorites(true)

        assertEquals(listOf(second), viewModel.shownAlbums().albums)
    }

    @Test
    fun `the albums are filtered on the given dispatcher, not on the main thread`() = runTest {
        repository.saved.value = albums
        val viewModel = observedViewModel(StandardTestDispatcher(testScheduler))
        runCurrent()

        viewModel.setQuery("missing")
        assertEquals(albums, viewModel.shownAlbums().albums)

        runCurrent()
        assertEquals(emptyList<Track>(), viewModel.shownAlbums().albums)
    }

    @Test
    fun `the search is restored after process death`() = runTest {
        repository.saved.value = albums
        observedViewModel().setQuery("missing")

        val restored = observedViewModel()

        assertEquals("missing", restored.shownAlbums().query)
        assertEquals(emptyList<Track>(), restored.shownAlbums().albums)
    }

    @Test
    fun `a favourite changed during a long visit to the details is already up to date on return`() = runTest {
        repository.saved.value = albums
        val viewModel = AlbumsViewModel(repository, favorites, savedState, Dispatchers.Main)
        val list = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        list.cancel()
        advanceTimeBy(60_000)

        favorites.ids.value = setOf(1)
        runCurrent()

        assertEquals(setOf(1), viewModel.shownAlbums().favoriteIds)
    }

    private fun AlbumsViewModel.shownAlbums() = uiState.value.content as AlbumsContent.Albums

    private fun AlbumsViewModel.shownTitles() = shownAlbums().albums.map(Track::title)

    private fun loaded(updateFailed: Boolean) = AlbumsUiState(AlbumsContent.Albums(albums, updateFailed))

    private fun TestScope.observedViewModel(filterDispatcher: CoroutineDispatcher = Dispatchers.Main) =
        AlbumsViewModel(repository, favorites, savedState, filterDispatcher).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }

    private class FakeAlbumRepository : AlbumRepository {
        val saved = MutableStateFlow(emptyList<Track>())
        var pending = CompletableDeferred<Result<Int>>()
        var refreshCount = 0

        override fun observeAlbums() = throw NotImplementedError("Not used yet")

        override fun observeTracks() = saved

        override fun observeTrack(id: Int) = throw NotImplementedError("The list does not read one album")

        override fun observeTracks(albumId: Int) = throw NotImplementedError("The list does not read one album")

        override suspend fun refreshAlbums(): Result<Int> {
            refreshCount++
            pending = CompletableDeferred()
            return pending.await()
        }

        fun succeed(albums: List<Track>) {
            saved.value = albums
            pending.complete(Result.success(albums.size))
        }

        fun fail() {
            pending.complete(Result.failure(IOException("offline")))
        }
    }
}
