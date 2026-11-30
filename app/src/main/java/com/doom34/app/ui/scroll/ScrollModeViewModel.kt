package com.doom34.app.ui.scroll

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.doom34.app.data.model.Post
import com.doom34.app.data.repo.LargeImageCache
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.navigation.ScrollRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A post in scroll mode, with the API page it came from. */
data class ScrollItem(val post: Post, val page: Int)

data class ScrollUiState(
    val items: List<ScrollItem> = emptyList(),
    /** Index in [items] to open at. */
    val startIndex: Int = 0,
    /** The range of API pages loaded so far (0-based). Grows in both directions as the user scrolls. */
    val firstPage: Int = 0,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val loadingNext: Boolean = false,
    val loadingPrevious: Boolean = false,
) {
    val hasMoreAfter: Boolean get() = lastPage + 1 < totalPages
    val hasMoreBefore: Boolean get() = firstPage > 0
}

/**
 * Scroll mode moves through the posts of the grid it was opened from (its BrowseSession). Near either end it
 * loads the next or previous API page of the same query, so browsing continues across pages without stopping.
 */
@HiltViewModel
class ScrollModeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessions: BrowseSessionStore,
    private val posts: PostRepository,
    private val userData: UserDataRepository,
    /** Original files for the tiled tall-image viewer, provided to the screen as LocalLargeImages. */
    val largeImages: LargeImageCache,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScrollRoute>()
    private val session = sessions.get(route.source)

    /** False if the process was recreated and the in-memory session is gone. The screen then just goes back. */
    val hasSession: Boolean = session != null

    private val _state = MutableStateFlow(
        session?.let { s ->
            ScrollUiState(
                items = s.posts.map { ScrollItem(it, s.page) },
                startIndex = s.startIndex,
                firstPage = s.page,
                lastPage = s.page,
                totalPages = s.totalPages,
            )
        } ?: ScrollUiState()
    )
    val state: StateFlow<ScrollUiState> = _state.asStateFlow()

    private val recorded = HashSet<Long>()

    /** The post being viewed, reported to the source grid when scroll mode closes (see [onCleared]). */
    private var current: ScrollItem? = null

    /** Call when the post at [index] becomes the one being viewed. */
    fun onCurrentIndexChanged(index: Int) {
        val s = _state.value
        val item = s.items.getOrNull(index) ?: return
        current = item
        if (recorded.add(item.post.id)) {
            viewModelScope.launch { userData.recordPostOpened(item.post.tags) }
        }
        if (index >= s.items.size - LOAD_THRESHOLD) loadNext()
        if (index < LOAD_THRESHOLD) loadPrevious()
    }

    private fun loadNext() {
        val s = _state.value
        val query = session?.query ?: return
        if (s.loadingNext || !s.hasMoreAfter) return
        _state.update { it.copy(loadingNext = true) }
        viewModelScope.launch {
            val page = s.lastPage + 1
            val loaded = fetch(query, page)
            _state.update { cur ->
                if (loaded == null) return@update cur.copy(loadingNext = false)
                val known = cur.items.mapTo(HashSet()) { it.post.id }
                cur.copy(
                    // Skip posts already shown. Pages can shift by a few posts if new ones were uploaded meanwhile.
                    items = cur.items + loaded.posts.filter { it.id !in known }.map { ScrollItem(it, page) },
                    lastPage = page,
                    totalPages = loaded.totalPages,
                    loadingNext = false,
                )
            }
        }
    }

    private fun loadPrevious() {
        val s = _state.value
        val query = session?.query ?: return
        if (s.loadingPrevious || !s.hasMoreBefore) return
        _state.update { it.copy(loadingPrevious = true) }
        viewModelScope.launch {
            val page = s.firstPage - 1
            val loaded = fetch(query, page)
            _state.update { cur ->
                if (loaded == null) return@update cur.copy(loadingPrevious = false)
                val known = cur.items.mapTo(HashSet()) { it.post.id }
                cur.copy(
                    // Lazy layouts keep the visible item in place by key, so prepending doesn't move what's on screen.
                    items = loaded.posts.filter { it.id !in known }.map { ScrollItem(it, page) } + cur.items,
                    firstPage = page,
                    loadingPrevious = false,
                )
            }
        }
    }

    /** Scroll mode is closing (its nav entry was popped): tell the grid it came from where the user ended up. */
    override fun onCleared() {
        val item = current ?: return
        sessions.reportExit(BrowseSessionStore.ScrollExit(route.source, item.page, item.post.id))
    }

    private suspend fun fetch(query: String, page: Int) = try {
        posts.search(query, page)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null // Silent: the user can keep viewing what's loaded. The next scroll near the edge retries.
    }

    private companion object {
        /** How close to either end (in posts) the next or previous page starts loading. */
        const val LOAD_THRESHOLD = 3
    }
}
