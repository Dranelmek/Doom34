package com.doom34.app.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.ui.components.TagMenuActions

/** The tag long-press menu's state and actions, backed by this screen's PostActionsViewModel. */
@Composable
fun PostActionsViewModel.tagMenuActions(): TagMenuActions {
    val favorites by favoriteTags.collectAsStateWithLifecycle()
    val blocked by blockedTags.collectAsStateWithLifecycle()
    return TagMenuActions(
        favorites = favorites,
        blocked = blocked,
        onToggleFavorite = ::toggleFavoriteTag,
        onToggleBlocked = ::toggleBlockedTag,
    )
}
