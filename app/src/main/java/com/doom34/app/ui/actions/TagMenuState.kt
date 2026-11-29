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
    val ethical by ethicalTags.collectAsStateWithLifecycle()
    val ethicalMode by ethicalMode.collectAsStateWithLifecycle()
    return TagMenuActions(
        favorites = favorites,
        blocked = blocked,
        ethical = ethical,
        ethicalMode = ethicalMode,
        onToggleFavorite = ::toggleFavoriteTag,
        onToggleBlocked = ::toggleBlockedTag,
        onToggleEthical = ::toggleEthicalTag,
    )
}
