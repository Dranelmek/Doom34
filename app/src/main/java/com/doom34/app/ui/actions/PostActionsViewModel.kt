package com.doom34.app.ui.actions

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.model.Post
import com.doom34.app.data.repo.MediaRepository
import com.doom34.app.data.repo.TagRepository
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.ui.browse.SearchRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the long-press sheet is showing. */
data class PostSheetState(
    val post: Post,
    /** True: the tag list. False: the action menu. */
    val showingTags: Boolean = false,
    /** Shown above the tag list, e.g. when the artist couldn't be identified. */
    val tagsNote: String? = null,
    val busy: Boolean = false,
)

/** One-off things the UI has to do: show a message, open a URL, or go to the Search tab. */
sealed interface PostActionEvent {
    data class Message(val text: String) : PostActionEvent
    data class OpenUrl(val url: String) : PostActionEvent
    data object OpenSearch : PostActionEvent
}

/**
 * The long-press menu (grid and scroll mode): favorite, tag list, search artist, copy, download, view in browser.
 * Each screen that hosts the sheet gets its own instance, which is shown by PostActionsSheet.
 */
@HiltViewModel
class PostActionsViewModel @Inject constructor(
    private val userData: UserDataRepository,
    private val tags: TagRepository,
    private val media: MediaRepository,
    private val searchRequests: SearchRequests,
) : ViewModel() {

    private val _sheet = MutableStateFlow<PostSheetState?>(null)
    val sheet: StateFlow<PostSheetState?> = _sheet.asStateFlow()

    val favoritePostIds: StateFlow<Set<Long>> = userData.data
        .map { d -> d.favoritePosts.mapTo(HashSet()) { it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favoriteTags: StateFlow<Set<String>> = userData.data
        .map { it.favoriteTags.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val blockedTags: StateFlow<Set<String>> = userData.data
        .map { it.blockedTags.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val ethicalTags: StateFlow<Set<String>> = userData.data
        .map { it.ethicalTags.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val ethicalMode: StateFlow<Boolean> = userData.data
        .map { it.ethicalMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _events = Channel<PostActionEvent>(Channel.BUFFERED)
    val events: Flow<PostActionEvent> = _events.receiveAsFlow()

    fun open(post: Post) {
        _sheet.value = PostSheetState(post)
    }

    fun dismiss() {
        _sheet.value = null
    }

    fun showTags(note: String? = null) = _sheet.update { it?.copy(showingTags = true, tagsNote = note, busy = false) }

    fun toggleFavorite() {
        val post = _sheet.value?.post ?: return
        val wasFavorite = post.id in favoritePostIds.value
        viewModelScope.launch { userData.toggleFavoritePost(post) }
        send(PostActionEvent.Message(if (wasFavorite) "Removed from favorites" else "Saved to Feed → Favorites"))
        dismiss()
    }

    /** Search [tag] in the Search tab. Also used by the tag list below images in scroll mode. */
    fun searchTag(tag: String) {
        searchRequests.request(tag)
        dismiss()
        send(PostActionEvent.OpenSearch)
    }

    fun searchArtist() {
        val post = _sheet.value?.post ?: return
        _sheet.update { it?.copy(busy = true) }
        viewModelScope.launch {
            val artists = tags.artistTags(post)
            when {
                artists == null -> showTags("Couldn't look up the artist. Tap the artist's tag below.")
                artists.isEmpty() -> showTags("This post has no artist tag.")
                // Usually there's just one. If there are several, search the first and list them all.
                else -> {
                    if (artists.size > 1) send(PostActionEvent.Message("Artists: ${artists.joinToString(", ")}"))
                    searchTag(artists.first())
                }
            }
        }
    }

    fun copyImage() {
        val post = _sheet.value?.post ?: return
        _sheet.update { it?.copy(busy = true) }
        viewModelScope.launch {
            try {
                media.copyImageToClipboard(post)
                // Android 13+ shows its own "copied" confirmation.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) send(PostActionEvent.Message("Image copied"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send(PostActionEvent.Message("Couldn't copy the image: ${e.message ?: "error"}"))
            }
            dismiss()
        }
    }

    fun download() {
        val post = _sheet.value?.post ?: return
        try {
            media.download(post)
            send(PostActionEvent.Message("Downloading to Pictures/Doom34…"))
        } catch (e: Exception) {
            send(PostActionEvent.Message("Couldn't start the download: ${e.message ?: "error"}"))
        }
        dismiss()
    }

    fun viewInBrowser() {
        val post = _sheet.value?.post ?: return
        send(PostActionEvent.OpenUrl(post.webUrl))
        dismiss()
    }

    /** Tag long-press menu: add or remove [tag] in the favorite tags (Random → from favorites). */
    fun toggleFavoriteTag(tag: String) {
        val was = tag in favoriteTags.value
        viewModelScope.launch { userData.toggleFavorite(tag) }
        send(PostActionEvent.Message(if (was) "Removed \"$tag\" from favorite tags" else "Added \"$tag\" to favorite tags"))
    }

    /** Tag long-press menu: block or unblock [tag]. */
    fun toggleBlockedTag(tag: String) {
        val was = tag in blockedTags.value
        viewModelScope.launch { userData.toggleBlocked(tag) }
        send(
            PostActionEvent.Message(
                if (was) "Unblocked \"$tag\"" else "Blocked \"$tag\". It's hidden from the next page you load.",
            )
        )
    }

    /** Tag long-press menu: add or remove [tag] in the ethical gooning list (Settings → Ethical gooning). */
    fun toggleEthicalTag(tag: String) {
        val was = tag in ethicalTags.value
        viewModelScope.launch { userData.toggleEthicalTag(tag) }
        val message = when {
            was -> "Removed \"$tag\" from the ethical gooning list"
            ethicalMode.value -> "Marked \"$tag\" as not ethical. It's hidden from the next page you load."
            else -> "Marked \"$tag\" as not ethical. Turn on Ethical gooning in Settings to hide it."
        }
        send(PostActionEvent.Message(message))
    }

    private fun send(event: PostActionEvent) {
        _events.trySend(event)
    }
}
