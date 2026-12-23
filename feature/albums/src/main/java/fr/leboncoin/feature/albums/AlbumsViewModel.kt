package fr.leboncoin.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val repository: AlbumRepository,
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())

    val uiState: StateFlow<AlbumsUiState> =
        combine(repository.observeAlbums(), refreshState) { albums, refresh ->
            AlbumsUiState(content = contentOf(albums, refresh), isRefreshing = refresh.isRunning)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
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

    private fun contentOf(albums: List<Album>, refresh: RefreshState): AlbumsContent {
        val failed = refresh.lastResult?.isFailure == true
        return when {
            albums.isNotEmpty() -> AlbumsContent.Albums(albums, updateFailed = failed)
            refresh.isRunning -> AlbumsContent.Loading
            failed -> AlbumsContent.Error
            refresh.lastResult?.getOrNull() == 0 -> AlbumsContent.Empty
            // Albums were received, but the database has not delivered them yet.
            else -> AlbumsContent.Loading
        }
    }

    private data class RefreshState(
        val isRunning: Boolean = false,
        val lastResult: Result<Int>? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
