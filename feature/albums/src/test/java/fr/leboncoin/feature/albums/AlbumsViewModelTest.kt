package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumsViewModelTest {

    private val mainDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(mainDispatcher)

    private val repository = FakeAlbumRepository()
    private val favorites = FakeFavoriteRepository()
    private val timeSource = TestTimeSource()
    private val albums = listOf(Album(id = 1, trackCount = 50, coverUrl = "cover"))

    @Test
    fun `shows loading while nothing is saved`() = runTest(mainDispatcher) {
        assertEquals(AlbumsUiState(AlbumsContent.Loading), observedViewModel().uiState.value)
    }

    @Test
    fun `shows albums once they are loaded`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()

        repository.succeed(albums)

        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `the update at start shows no indicator`() = runTest(mainDispatcher) {
        repository.albums.value = albums

        val viewModel = observedViewModel()

        assertEquals(1, repository.refreshCount)
        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `an update asked by the user shows the indicator until it ends`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()
        repository.succeed(albums)

        viewModel.refresh()
        advanceTimeBy(5_000)
        assertEquals(loaded(updateFailed = false).copy(isRefreshing = true), viewModel.uiState.value)

        repository.succeed(albums)
        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
        assertEquals(2, repository.refreshCount)
    }

    @Test
    fun `the indicator is seen even when the update fails at once`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()
        repository.succeed(albums)

        viewModel.refresh()
        repository.fail()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRefreshing)

        advanceTimeBy(501)
        assertEquals(loaded(updateFailed = true), viewModel.uiState.value)
    }

    @Test
    fun `a pull during the update at start waits for it instead of starting another`() = runTest(mainDispatcher) {
        repository.albums.value = albums
        val viewModel = observedViewModel()

        viewModel.refresh()
        viewModel.refresh()
        advanceTimeBy(5_000)
        assertTrue(viewModel.uiState.value.isRefreshing)

        repository.succeed(albums)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `a return updates only when the last check is an hour old, without an indicator`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()
        repository.succeed(albums)

        timeSource += 59.minutes
        viewModel.refreshIfOld()
        assertEquals(1, repository.refreshCount)

        timeSource += 1.minutes
        viewModel.refreshIfOld()
        assertEquals(2, repository.refreshCount)
        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `the hour starts again after each check, also one asked by the user`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()
        repository.succeed(albums)
        timeSource += 50.minutes
        viewModel.refresh()
        repository.succeed(albums)

        timeSource += 50.minutes
        viewModel.refreshIfOld()

        assertEquals(2, repository.refreshCount)
    }

    @Test
    fun `a failed check counts too, because the screen offers Retry`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()
        repository.fail()

        timeSource += 59.minutes
        viewModel.refreshIfOld()

        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `a return does not start a second update while one is running`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()

        timeSource += 60.minutes
        viewModel.refreshIfOld()

        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `keeps saved albums and reports a failed update`() = runTest(mainDispatcher) {
        repository.albums.value = albums
        val viewModel = observedViewModel()

        repository.fail()

        assertEquals(loaded(updateFailed = true), viewModel.uiState.value)
    }

    @Test
    fun `keeps the notice during a retry and removes it after a success`() = runTest(mainDispatcher) {
        repository.albums.value = albums
        val viewModel = observedViewModel()
        repository.fail()

        viewModel.refresh()
        assertEquals(loaded(updateFailed = true).copy(isRefreshing = true), viewModel.uiState.value)

        repository.succeed(albums)
        advanceTimeBy(501)
        assertEquals(loaded(updateFailed = false), viewModel.uiState.value)
    }

    @Test
    fun `shows an error when nothing is saved and the load fails, and loading during a retry`() =
        runTest(mainDispatcher) {
            val viewModel = observedViewModel()

            repository.fail()
            assertEquals(AlbumsUiState(AlbumsContent.Error), viewModel.uiState.value)

            viewModel.refresh()
            assertEquals(AlbumsContent.Loading, viewModel.uiState.value.content)
        }

    @Test
    fun `shows empty when the feed has no albums`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()

        repository.succeed(emptyList())

        assertEquals(AlbumsUiState(AlbumsContent.Empty), viewModel.uiState.value)
    }

    @Test
    fun `never shows empty while received albums are still being saved`() = runTest(mainDispatcher) {
        val viewModel = observedViewModel()

        repository.pending.complete(Result.success(1))

        assertEquals(AlbumsUiState(AlbumsContent.Loading), viewModel.uiState.value)
    }

    @Test
    fun `a search finds the titles that contain every word, in any order and case`() = runTest(mainDispatcher) {
        repository.save("qui est esse", "est quidem", "esse", "QUI non EST")
        val viewModel = observedViewModel()

        viewModel.setQuery("  est   Qui ")
        assertEquals(listOf("qui est esse", "est quidem", "QUI non EST"), viewModel.foundTitles())
        assertEquals("est   Qui", viewModel.search()?.query)

        viewModel.setQuery("missing")
        assertEquals(emptyList<String>(), viewModel.foundTitles())

        viewModel.setQuery(" \t ")
        assertEquals(null, viewModel.search())
    }

    @Test
    fun `the tracks are read only while the user is searching`() = runTest(mainDispatcher) {
        repository.save("title")
        val viewModel = observedViewModel()
        assertEquals(0, repository.trackReads)

        viewModel.setQuery("t")
        viewModel.setQuery("ti")
        assertEquals(1, repository.trackReads)
    }

    @Test
    fun `marks and unmarks favourites in the results`() = runTest(mainDispatcher) {
        repository.save("title")
        val viewModel = observedViewModel()
        viewModel.setQuery("title")

        viewModel.setFavorite(1, isFavorite = true)
        assertEquals(setOf(1), viewModel.search()?.favoriteIds)

        viewModel.setFavorite(1, isFavorite = false)
        assertEquals(emptySet<Int>(), viewModel.search()?.favoriteIds)
    }

    @Test
    fun `the tracks are filtered on the given dispatcher, not on the main thread`() = runTest(mainDispatcher) {
        repository.save("title")
        val viewModel = observedViewModel(StandardTestDispatcher(testScheduler))
        runCurrent()

        viewModel.setQuery("title")
        assertEquals(null, viewModel.search())

        runCurrent()
        assertEquals(listOf("title"), viewModel.foundTitles())
    }

    @Test
    fun `a favourite changed during a long visit to a track is already up to date on return`() =
        runTest(mainDispatcher) {
            repository.save("title")
            val viewModel = AlbumsViewModel(repository, favorites, Dispatchers.Main, timeSource)
            val screen = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            viewModel.setQuery("title")
            screen.cancel()
            advanceTimeBy(60_000)

            favorites.ids.value = setOf(1)
            runCurrent()

            assertEquals(setOf(1), viewModel.search()?.favoriteIds)
        }

    private fun AlbumsViewModel.search() = (uiState.value.content as AlbumsContent.Loaded).search

    private fun AlbumsViewModel.foundTitles() = search()?.tracks?.map(Track::title)

    private fun loaded(updateFailed: Boolean) = AlbumsUiState(AlbumsContent.Loaded(albums, updateFailed))

    private fun TestScope.observedViewModel(filterDispatcher: CoroutineDispatcher = Dispatchers.Main) =
        AlbumsViewModel(repository, favorites, filterDispatcher, timeSource).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }

    private inner class FakeAlbumRepository : AlbumRepository {
        val albums = MutableStateFlow(emptyList<Album>())
        private val tracks = MutableStateFlow(emptyList<Track>())
        var pending = CompletableDeferred<Result<Int>>()
        var refreshCount = 0
        var trackReads = 0

        override fun observeAlbums() = albums

        override fun observeTracks() = tracks.onStart { trackReads++ }

        override fun observeTracks(albumId: Int) = throw NotImplementedError("The list does not read one album")

        override fun observeTrack(id: Int) = throw NotImplementedError("The list does not read one track")

        override suspend fun refreshAlbums(): Result<Int> {
            refreshCount++
            pending = CompletableDeferred()
            return pending.await()
        }

        fun save(vararg titles: String) {
            albums.value = this@AlbumsViewModelTest.albums
            tracks.value = titles.mapIndexed { index, title ->
                Track(id = index + 1, albumId = 1, title = title, imageUrl = "", thumbnailUrl = "")
            }
        }

        fun succeed(albums: List<Album>) {
            this.albums.value = albums
            pending.complete(Result.success(albums.size))
        }

        fun fail() {
            pending.complete(Result.failure(IOException("offline")))
        }
    }
}
