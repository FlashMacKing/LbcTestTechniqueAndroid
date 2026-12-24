package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val tracks = List(3) { index ->
        Track(id = index + 1, albumId = 1, title = "title", imageUrl = "", thumbnailUrl = "")
    }
    private val favorites = FakeFavoriteRepository(tracks).apply { ids.value = setOf(1, 2, 3) }

    @Test
    fun `shows nothing until the favourites are read`() = runTest {
        assertEquals(FavoritesUiState(tracks = null), FavoritesViewModel(favorites).uiState.value)
    }

    @Test
    fun `a removed favourite can be brought back to the same place`() = runTest {
        val viewModel = observedViewModel()

        viewModel.remove(2)
        assertEquals(FavoritesUiState(listOf(tracks[0], tracks[2]), removedId = 2), viewModel.uiState.value)

        viewModel.undoRemove()
        assertEquals(FavoritesUiState(tracks), viewModel.uiState.value)
    }

    @Test
    fun `only the last removed favourite can be brought back`() = runTest {
        val viewModel = observedViewModel()

        viewModel.remove(1)
        viewModel.remove(2)
        viewModel.undoRemove()
        viewModel.undoRemove()

        assertEquals(FavoritesUiState(listOf(tracks[1], tracks[2])), viewModel.uiState.value)
    }

    @Test
    fun `undo does nothing once its time is over`() = runTest {
        val viewModel = observedViewModel()
        viewModel.remove(1)

        viewModel.forgetRemoved()
        viewModel.undoRemove()

        assertEquals(FavoritesUiState(listOf(tracks[1], tracks[2])), viewModel.uiState.value)
    }

    @Test
    fun `undo is not offered when the track is a favourite again, or could not be removed`() = runTest {
        val viewModel = observedViewModel()
        viewModel.remove(1)
        favorites.ids.value += 1
        assertEquals(FavoritesUiState(tracks), viewModel.uiState.value)

        favorites.canSave = false
        viewModel.remove(2)
        assertEquals(FavoritesUiState(tracks), viewModel.uiState.value)
    }

    private fun TestScope.observedViewModel() = FavoritesViewModel(favorites).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}
