package com.doom34.app.ui.browse

import com.doom34.app.data.model.PageResult
import com.doom34.app.data.model.Post
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Which tab opened scroll mode. Scroll mode cycles through that tab's posts. */
enum class BrowseSource { SEARCH, FEED, RANDOM, FAVORITES }

/**
 * The list of posts a user was looking at when they tapped one.
 * Scroll mode moves through [posts] and loads the next/previous API page (same [query]) past either end.
 */
data class BrowseSession(
    val source: BrowseSource,
    val query: String,
    val page: Int,
    val totalPages: Int,
    val posts: List<Post>,
    val startIndex: Int,
)

/**
 * Hands a [BrowseSession] from a grid screen to scroll mode, so the post list doesn't have to go
 * through navigation arguments (which would be too large). The grid writes the session, navigates to
 * `ScrollRoute(source)`, and ScrollModeViewModel reads it.
 */
@Singleton
class BrowseSessionStore @Inject constructor() {
    private val sessions = ConcurrentHashMap<BrowseSource, BrowseSession>()

    fun put(session: BrowseSession) {
        sessions[session.source] = session
    }

    fun get(source: BrowseSource): BrowseSession? = sessions[source]

    /**
     * Where the user was when scroll mode closed: the API page and post. The grid it came from listens for this, then
     * switches to that page and scrolls to that post (PagedGridViewModel.onScrollExit).
     */
    data class ScrollExit(val source: BrowseSource, val page: Int, val postId: Long)

    private val _exits = MutableSharedFlow<ScrollExit>(extraBufferCapacity = 4)
    val exits: SharedFlow<ScrollExit> = _exits.asSharedFlow()

    fun reportExit(exit: ScrollExit) {
        _exits.tryEmit(exit)
    }
}

/** UI state shared by every grid tab (Search / Feed / Random). */
data class GridUiState(
    val query: String = "",
    /** The page requested most recently (0-based). It's kept even if loading fails, so Retry reloads the same page. */
    val page: Int = 0,
    val result: PageResult? = null,
    val loading: Boolean = false,
    val error: LoadError? = null,
    /** After returning from scroll mode, the grid scrolls to this post once it's on screen, then clears it. */
    val focusPostId: Long? = null,
)
