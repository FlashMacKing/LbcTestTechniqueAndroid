package fr.leboncoin.feature.albums

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import fr.leboncoin.feature.albums.di.FilterDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val repository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
    private val savedStateHandle: SavedStateHandle,
    @FilterDispatcher filterDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())

    val uiState: StateFlow<AlbumsUiState> =
        combine(
            repository.observeAlbums(),
            favoriteRepository.observeFavoriteIds(),
            savedStateHandle.getStateFlow(ONLY_FAVORITES, false),
            savedStateHandle.getStateFlow(QUERY, ""),
            refreshState,
        ) { albums, favoriteIds, onlyFavorites, query, refresh ->
            AlbumsUiState(
                content = contentOf(albums, favoriteIds, onlyFavorites, query, refresh),
                isRefreshing = refresh.isRunning,
            )
        }
            // Searching thousands of titles for each letter would slow down typing on the main thread.
            .flowOn(filterDispatcher)
            .stateIn(
                scope = viewModelScope,
                // Keeps following the database behind the details, so the list never returns with an old heart.
                started = SharingStarted.Lazily,
                // Shown until the database answers. A refresh is already running by then.
                initialValue = AlbumsUiState(AlbumsContent.Loading, isRefreshing = true),
            )

    init {
        refresh()
    }

    fun refresh() {
        if (refreshState.value.isRunning) return
        // The previous result stays until the new one arrives, so the notice does not flicker.
        refreshState.value = refreshState.value.copy(isRunning = true)
        viewModelScope.launch {
            refreshState.value = RefreshState(lastResult = repository.refreshAlbums())
        }
    }

    fun setFavorite(id: Int, isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }

    /** Kept in the saved state, so the filter survives process death. */
    fun setOnlyFavorites(onlyFavorites: Boolean) {
        savedStateHandle[ONLY_FAVORITES] = onlyFavorites
    }

    /** Kept in the saved state, so the search survives process death. */
    fun setQuery(query: String) {
        savedStateHandle[QUERY] = query
    }

    private fun contentOf(
        albums: List<Album>,
        favoriteIds: Set<Int>,
        onlyFavorites: Boolean,
        query: String,
        refresh: RefreshState,
    ): AlbumsContent {
        val failed = refresh.lastResult?.isFailure == true
        return when {
            albums.isNotEmpty() -> AlbumsContent.Albums(
                albums = (if (onlyFavorites) albums.filter { it.id in favoriteIds } else albums).search(query),
                updateFailed = failed,
                favoriteIds = favoriteIds,
                onlyFavorites = onlyFavorites,
                query = query,
            )
            refresh.isRunning -> AlbumsContent.Loading
            failed -> AlbumsContent.Error
            refresh.lastResult?.getOrNull() == 0 -> AlbumsContent.Empty
            // Albums were received, but the database has not delivered them yet.
            else -> AlbumsContent.Loading
        }
    }

    /** The albums whose title contains every word of [query], in any order. */
    private fun List<Album>.search(query: String): List<Album> {
        if (query.isBlank()) return this
        val words = query.trim().split(whitespace)
        return filter { album -> words.all { album.title.contains(it, ignoreCase = true) } }
    }

    private data class RefreshState(
        val isRunning: Boolean = false,
        val lastResult: Result<Int>? = null,
    )

    private companion object {
        const val ONLY_FAVORITES = "onlyFavorites"
        const val QUERY = "query"
        val whitespace = Regex("\\s+")
    }
}
