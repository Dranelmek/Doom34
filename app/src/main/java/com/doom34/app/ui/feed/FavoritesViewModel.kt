package com.doom34.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.Rule34Api
import com.doom34.app.data.model.PageResult
import com.doom34.app.data.model.Post
import com.doom34.app.data.repo.TagFilter
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSession
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.GridUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Feed → Favorites: the posts saved with "Favorite" in the long-press menu. Everything is local (no API),
 * paged 42 at a time like the other grids. Blocked tags are hidden here too.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    userData: UserDataRepository,
    private val sessions: BrowseSessionStore,
) : ViewModel() {

    private val page = MutableStateFlow(0)

    private val favorites: StateFlow<List<Post>> = userData.data
        .map { d -> TagFilter.filterPosts(d.favoritePosts, d.excludedTags.toSet()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Post to scroll to after returning from scroll mode. */
    private val focus = MutableStateFlow<Long?>(null)

    val state: StateFlow<GridUiState> = combine(favorites, page, focus) { posts, requested, focusId ->
        val pageSize = Rule34Api.PAGE_SIZE
        val lastPage = ((posts.size - 1) / pageSize).coerceAtLeast(0)
        val p = requested.coerceIn(0, lastPage)
        GridUiState(
            page = p,
            result = PageResult(
                posts = posts.drop(p * pageSize).take(pageSize),
                totalCount = posts.size,
                page = p,
                pageSize = pageSize,
            ),
            focusPostId = focusId,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, GridUiState(loading = true))

    init {
        // Scroll mode over favorites covers all of them, so work out which local page the last viewed post is on.
        viewModelScope.launch {
            sessions.exits.filter { it.source == BrowseSource.FAVORITES }.collect { exit ->
                val index = favorites.value.indexOfFirst { it.id == exit.postId }
                if (index >= 0) {
                    page.value = index / Rule34Api.PAGE_SIZE
                    focus.value = exit.postId
                }
            }
        }
    }

    fun consumeFocus() {
        focus.value = null
    }

    val count: StateFlow<Int> = favorites.map { it.size }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun goToPage(p: Int) {
        page.value = p
    }

    /** Scroll mode gets *all* favorites, starting at the tapped one, so you can scroll through all of them. */
    fun openPost(index: Int) {
        val all = favorites.value
        val start = state.value.page * Rule34Api.PAGE_SIZE + index
        if (start !in all.indices) return
        sessions.put(
            BrowseSession(
                source = BrowseSource.FAVORITES,
                query = "",
                page = 0,
                totalPages = 1, // Nothing more to load from the API.
                posts = all,
                startIndex = start,
            )
        )
    }
}
