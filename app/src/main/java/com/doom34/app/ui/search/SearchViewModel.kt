package com.doom34.app.ui.search

import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.data.model.TagInput
import com.doom34.app.data.model.TagSuggestion
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.TagRepository
import com.doom34.app.data.repo.UserDataRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.PagedGridViewModel
import com.doom34.app.ui.browse.SearchRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    posts: PostRepository,
    sessions: BrowseSessionStore,
    credentials: CredentialsHolder,
    private val userData: UserDataRepository,
    private val tags: TagRepository,
    searchRequests: SearchRequests,
) : PagedGridViewModel(posts, sessions, credentials, BrowseSource.SEARCH) {

    /** The text in the field, which can differ from the query of the results shown. */
    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    /** Autocomplete for the tag being typed (the last word). Empty when there's nothing to suggest. */
    private val _suggestions = MutableStateFlow<List<TagSuggestion>>(emptyList())
    val suggestions: StateFlow<List<TagSuggestion>> = _suggestions.asStateFlow()
    private var suggestJob: Job? = null

    init {
        // Searches started elsewhere (a tag tapped in scroll mode, "Search artist", …).
        // This must come after every property submit() uses (_input, _suggestions), because launch can run immediately.
        viewModelScope.launch {
            searchRequests.pending.filterNotNull().collect {
                val query = searchRequests.consume() ?: return@collect
                _input.value = query
                submit()
            }
        }
    }

    /** True on the empty landing page: no results, nothing loading, and an empty field. Back then means "exit?". */
    val isAtLanding: StateFlow<Boolean> = combine(state, _input) { s, input ->
        input.isBlank() && s.result == null && !s.loading && s.error == null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Back to the empty landing page (the back button does this from any tab). */
    fun resetToLanding() {
        _input.value = ""
        clearSuggestions()
        clear()
    }

    fun onInputChange(value: String) {
        _input.value = value
        suggestFor(value)
    }

    /** Replaces the word being typed with [suggestion], ready for the next tag. */
    fun applySuggestion(suggestion: TagSuggestion) {
        _input.value = TagInput.replaceLastTerm(_input.value, suggestion.tag)
        clearSuggestions()
    }

    fun dismissSuggestions() = clearSuggestions()

    /** Start a new search from the field (Search / Go). */
    fun submit() {
        clearSuggestions()
        val query = _input.value.trim()
        viewModelScope.launch { userData.recordSearch(query.split(' ')) }
        load(query, 0)
    }

    /** Debounced, so typing quickly sends one request instead of one per letter. */
    private fun suggestFor(input: String) {
        suggestJob?.cancel()
        val term = TagInput.lastTerm(input)
        if (term.length < MIN_SUGGEST_LENGTH) {
            _suggestions.value = emptyList()
            return
        }
        suggestJob = viewModelScope.launch {
            delay(SUGGEST_DEBOUNCE_MS)
            _suggestions.value = tags.autocomplete(term).take(MAX_SUGGESTIONS)
        }
    }

    private fun clearSuggestions() {
        suggestJob?.cancel()
        _suggestions.value = emptyList()
    }

    private companion object {
        const val MIN_SUGGEST_LENGTH = 2
        const val SUGGEST_DEBOUNCE_MS = 250L
        const val MAX_SUGGESTIONS = 8
    }
}
