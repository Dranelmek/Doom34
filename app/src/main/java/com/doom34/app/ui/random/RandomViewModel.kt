package com.doom34.app.ui.random

import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.data.repo.PostRepository
import com.doom34.app.data.repo.TagRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.BrowseSessionStore
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.browse.PagedGridViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Random tab: searches one random existing tag, or a random favorite when "from favorites" is on.
 * The tag is the grid's query, and the ☆ next to it toggles it in favorites.
 */
@HiltViewModel
class RandomViewModel @Inject constructor(
    posts: PostRepository,
    sessions: BrowseSessionStore,
    credentials: CredentialsHolder,
    private val tags: TagRepository,
    private val userData: UserDataRepository,
) : PagedGridViewModel(posts, sessions, credentials, BrowseSource.RANDOM) {

    private val _fromFavorites = MutableStateFlow(false)
    val fromFavorites: StateFlow<Boolean> = _fromFavorites.asStateFlow()

    val favorites: StateFlow<List<String>> = userData.data
        .map { it.favoriteTags }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var rollJob: Job? = null

    init {
        roll()
    }

    /** Pick a new tag and load its first page. */
    fun roll() {
        rollJob?.cancel()
        showLoading()
        rollJob = viewModelScope.launch {
            try {
                val data = userData.snapshot()
                val blocked = data.excludedTags.toSet()
                val favs = data.favoriteTags.filter { it !in blocked }
                val current = state.value.query
                val tag = if (_fromFavorites.value && favs.isNotEmpty()) {
                    // Avoid rolling the same favorite twice in a row when there's a choice.
                    (favs - current).ifEmpty { favs }.random()
                } else {
                    rollUnblockedTag(blocked)
                }
                load(tag, 0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    private suspend fun rollUnblockedTag(blocked: Set<String>): String {
        repeat(MAX_ROLLS) {
            val tag = tags.randomTag()
            if (tag != null && tag !in blocked) return tag
        }
        throw IllegalStateException("Couldn't find a random tag. Try again.")
    }

    fun setFromFavorites(value: Boolean) {
        if (_fromFavorites.value == value) return
        _fromFavorites.value = value
        roll()
    }

    fun toggleFavorite() {
        val tag = state.value.query
        if (tag.isNotBlank()) viewModelScope.launch { userData.toggleFavorite(tag) }
    }

    /** If the tag itself couldn't be picked, roll again. Otherwise reload the same tag and page. */
    override fun retry() {
        if (state.value.query.isBlank()) roll() else super.retry()
    }

    private companion object {
        const val MAX_ROLLS = 5
    }
}
