package com.doom34.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSession
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.GridUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val posts: PostRepository,
    private val userData: UserDataRepository,
    private val sessions: BrowseSessionStore,
) : ViewModel() {

    private val _state = MutableStateFlow(GridUiState())
    val state: StateFlow<GridUiState> = _state.asStateFlow()

    /** The text in the field, which can differ from the query of the results shown. */
    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private var loadJob: Job? = null

    fun onInputChange(value: String) {
        _input.value = value
    }

    /** Start a new search from the field (Search / Go). */
    fun submit() {
        val query = _input.value.trim()
        viewModelScope.launch { userData.recordSearch(query.split(' ')) }
        load(query, 0)
    }

    fun goToPage(page: Int) = load(_state.value.query, page)

    private fun load(query: String, page: Int) {
        loadJob?.cancel()
        _state.update { it.copy(query = query, loading = true, error = null) }
        loadJob = viewModelScope.launch {
            runCatching { posts.search(query, page) }
                .onSuccess { result -> _state.update { it.copy(result = result, loading = false) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message ?: "Request failed") } }
        }
    }

    /** Called before navigating to scroll mode. */
    fun openPost(index: Int) {
        val s = _state.value
        val result = s.result ?: return
        sessions.put(
            BrowseSession(
                source = BrowseSource.SEARCH,
                query = s.query,
                page = result.page,
                totalPages = result.totalPages,
                posts = result.posts,
                startIndex = index,
            )
        )
    }
}
