package com.doom34.app.ui.feed

import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.data.feed.FeedQueryGenerator
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.PagedGridViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Feed tab: each refresh builds a new 1–3 tag query from the user's data (FeedQueryGenerator) and shows it like a search.
 * If a generated query has no results, it tries a few more before showing "No results".
 */
@HiltViewModel
class FeedViewModel @Inject constructor(
    posts: PostRepository,
    sessions: BrowseSessionStore,
    credentials: CredentialsHolder,
    private val userData: UserDataRepository,
) : PagedGridViewModel(posts, sessions, credentials, BrowseSource.FEED) {

    init {
        refresh()
    }

    fun refresh() = generateAndLoad(attempt = 1)

    private fun generateAndLoad(attempt: Int) {
        showLoading()
        viewModelScope.launch {
            val query = FeedQueryGenerator.generate(userData.snapshot()).joinToString(" ")
            // An empty query means "latest posts". It can't come back empty, so no retry is needed.
            val retry = if (attempt < MAX_ATTEMPTS && query.isNotEmpty()) ({ generateAndLoad(attempt + 1) }) else null
            load(query, 0, onEmpty = retry)
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 4
    }
}
