package com.doom34.app.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.data.model.PageResult
import com.doom34.app.data.repo.PostRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared logic for the grid tabs (Search, Feed, Random): loading a page for a query, paging, errors and retry,
 * and handing the visible posts to scroll mode. Subclasses only decide *what* query to run.
 */
abstract class PagedGridViewModel(
    private val posts: PostRepository,
    private val sessions: BrowseSessionStore,
    private val credentials: CredentialsHolder,
    private val source: BrowseSource,
) : ViewModel() {

    private val _state = MutableStateFlow(GridUiState())
    val state: StateFlow<GridUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        // When scroll mode (opened from this grid) closes, go to where the user ended up.
        viewModelScope.launch {
            sessions.exits.filter { it.source == source }.collect(::onScrollExit)
        }
    }

    /**
     * Shows the page the user scrolled to and scrolls to the post they were on. If it's still the same page, there's no
     * reload, only the scroll.
     */
    private fun onScrollExit(exit: BrowseSessionStore.ScrollExit) {
        val s = _state.value
        if (s.result?.page == exit.page) {
            _state.update { it.copy(focusPostId = exit.postId) }
        } else if (s.result != null) {
            load(s.query, exit.page, focusPostId = exit.postId)
        }
    }

    /** The grid has scrolled to [GridUiState.focusPostId]. */
    fun consumeFocus() = _state.update { it.copy(focusPostId = null) }

    fun goToPage(page: Int) = load(_state.value.query, page)

    open fun retry() = load(_state.value.query, _state.value.page)

    /** Back to the initial state with no results, cancelling any load. */
    protected fun clear() {
        loadJob?.cancel()
        _state.value = GridUiState()
    }

    /**
     * Loads [page] of [query], cancelling any load in progress.
     * [onEmpty] runs instead of showing "No results" when page 0 comes back empty. The Feed uses it to try another query.
     */
    protected fun load(query: String, page: Int, onEmpty: (() -> Unit)? = null, focusPostId: Long? = null) {
        loadJob?.cancel()
        _state.update { it.copy(query = query, page = page, loading = true, error = null, focusPostId = focusPostId) }
        loadJob = viewModelScope.launch {
            try {
                val result = posts.search(query, page)
                if (result.posts.isEmpty() && page == 0 && onEmpty != null) {
                    onEmpty()
                } else {
                    _state.update { it.copy(result = result, loading = false) }
                    onLoaded(result)
                }
            } catch (e: CancellationException) {
                throw e // A newer load replaced this one. Leave its state alone.
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    /** Called after a page loads successfully. */
    protected open fun onLoaded(result: PageResult) {}

    /** Show the spinner while a subclass does work before [load], such as picking a random tag. */
    protected fun showLoading() {
        loadJob?.cancel()
        _state.update { it.copy(loading = true, error = null) }
    }

    protected fun showError(e: Throwable) {
        val hasCredentials = credentials.userId.isNotBlank() && credentials.apiKey.isNotBlank()
        _state.update { it.copy(loading = false, error = LoadError.from(e, hasCredentials)) }
    }

    /** Call before navigating to scroll mode. */
    fun openPost(index: Int) {
        val s = _state.value
        val result = s.result ?: return
        sessions.put(
            BrowseSession(
                source = source,
                query = s.query,
                page = result.page,
                totalPages = result.totalPages,
                posts = result.posts,
                startIndex = index,
            )
        )
    }
}
