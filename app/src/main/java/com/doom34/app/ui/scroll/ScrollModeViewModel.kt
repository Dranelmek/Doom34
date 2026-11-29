package com.doom34.app.ui.scroll

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSession
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.navigation.ScrollRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScrollModeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    sessions: BrowseSessionStore,
    private val userData: UserDataRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScrollRoute>()

    /** Null if the process died and the in-memory session is gone. The screen then just goes back. */
    val session: BrowseSession? = sessions.get(route.source)

    // TODO(scroll): expose a StateFlow of posts that grows when the user passes either end,
    //  loading page ± 1 with PostRepository.search(session.query, ...).

    /** Learn from what the user opens. Call it when a post becomes the current one. */
    fun onPostShown(index: Int) {
        val post = session?.posts?.getOrNull(index) ?: return
        viewModelScope.launch { userData.recordPostOpened(post.tags) }
    }
}
