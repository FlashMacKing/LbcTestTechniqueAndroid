package fr.leboncoin.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.Track
import fr.leboncoin.domain.repository.AlbumRepository
import fr.leboncoin.domain.repository.FavoriteRepository
import fr.leboncoin.feature.albums.di.FilterDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours
import kotlin.time.TimeSource

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val repository: AlbumRepository,
    private val favoriteRepository: FavoriteRepository,
    @FilterDispatcher filterDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
) : ViewModel() {

    /** Follows the search field, which owns the text and saves it. */
    private val query = MutableStateFlow("")
    private val update = MutableStateFlow(UpdateState())
    private var updateJob: Job? = null
    private var lastUpdate = timeSource.markNow()

    val uiState: StateFlow<AlbumsUiState> =
        combine(repository.observeAlbums(), observeSearch(), update) { albums, search, update ->
            AlbumsUiState(
                content = contentOf(albums, search, update),
                isRefreshing = update.isRequested,
            )
        }
            // Searching thousands of titles for each letter would slow down typing on the main thread.
            .flowOn(filterDispatcher)
            .stateIn(
                scope = viewModelScope,
                // Keeps following the database behind a track, so the results never return with an old heart.
                started = SharingStarted.Lazily,
                initialValue = AlbumsUiState(),
            )

    init {
        update()
    }

    /** For a return to the screen: an app that stays open for days would otherwise never update by itself. */
    fun refreshIfOld() {
        if (lastUpdate.elapsedNow() >= MAX_AGE) update()
    }

    /** For the user: shows the indicator until the running update, or a new one, ends. */
    fun refresh() {
        if (update.value.isRequested) return
        update.update { it.copy(isRequested = true) }
        val job = update()
        viewModelScope.launch {
            // An update can fail at once when offline. The pull indicator stays stuck if it never sees the start.
            delay(MIN_INDICATOR_MILLIS)
            job.join()
            update.update { it.copy(isRequested = false) }
        }
    }

    fun setFavorite(id: Int, isFavorite: Boolean) {
        viewModelScope.launch { favoriteRepository.setFavorite(id, isFavorite) }
    }

    fun setQuery(query: String) {
        this.query.value = query
    }

    private fun update(): Job = updateJob?.takeIf { it.isActive } ?: viewModelScope.launch {
        // The previous result stays until the new one arrives, so the notice does not flicker.
        update.update { it.copy(isRunning = true) }
        lastUpdate = timeSource.markNow()
        val result = repository.refreshAlbums()
        update.update { it.copy(isRunning = false, lastResult = result) }
    }.also { updateJob = it }

    /** Reads the thousands of tracks only while the user is searching. Null until they are read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSearch(): Flow<SearchResults?> =
        query.map(String::isNotBlank).distinctUntilChanged().flatMapLatest { isSearching ->
            if (!isSearching) return@flatMapLatest flowOf(null)
            combine(
                repository.observeTracks(),
                favoriteRepository.observeFavoriteIds(),
                query,
            ) { tracks, favoriteIds, query ->
                if (query.isBlank()) null else SearchResults(query.trim(), tracks.search(query), favoriteIds)
            }
        }

    private fun contentOf(albums: List<Album>, search: SearchResults?, update: UpdateState): AlbumsContent {
        val failed = update.lastResult?.isFailure == true
        return when {
            albums.isNotEmpty() -> AlbumsContent.Loaded(albums, updateFailed = failed, search = search)
            update.isRunning -> AlbumsContent.Loading
            failed -> AlbumsContent.Error
            update.lastResult?.getOrNull() == 0 -> AlbumsContent.Empty
            // Albums were received, but the database has not delivered them yet.
            else -> AlbumsContent.Loading
        }
    }

    /** The tracks whose title contains every word of [query], in any order. */
    private fun List<Track>.search(query: String): List<Track> {
        val words = query.trim().split(whitespace)
        return filter { track -> words.all { track.title.contains(it, ignoreCase = true) } }
    }

    private data class UpdateState(
        val isRunning: Boolean = false,
        val isRequested: Boolean = false,
        val lastResult: Result<Int>? = null,
    )

    private companion object {
        const val MIN_INDICATOR_MILLIS = 500L
        val MAX_AGE = 1.hours
        val whitespace = Regex("\\s+")
    }
}
