package com.doom34.app.ui.search

import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.PagedGridViewModel
import com.doom34.app.ui.browse.SearchRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    posts: PostRepository,
    sessions: BrowseSessionStore,
    credentials: CredentialsHolder,
    private val userData: UserDataRepository,
    searchRequests: SearchRequests,
) : PagedGridViewModel(posts, sessions, credentials, BrowseSource.SEARCH) {

    /** The text in the field, which can differ from the query of the results shown. */
    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    init {
        // Searches started elsewhere (a tag tapped in scroll mode, "Search artist", …).
        // This must come after _input is declared, because launch can run immediately.
        viewModelScope.launch {
            searchRequests.pending.filterNotNull().collect {
                val query = searchRequests.consume() ?: return@collect
                _input.value = query
                submit()
            }
        }
    }

    fun onInputChange(value: String) {
        _input.value = value
    }

    /** Start a new search from the field (Search / Go). */
    fun submit() {
        val query = _input.value.trim()
        viewModelScope.launch { userData.recordSearch(query.split(' ')) }
        load(query, 0)
    }
}
