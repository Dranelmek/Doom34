package com.doom34.app.ui.feed

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.ui.actions.PostActionsSheet
import com.doom34.app.ui.actions.PostActionsViewModel
import com.doom34.app.ui.actions.tagMenuActions
import com.doom34.app.ui.components.TagWithMenu
import com.doom34.app.ui.components.GridMiniPageSelector
import com.doom34.app.ui.components.PagedGridContent

/** The ⭐ tab: the generated Feed, or your saved Favorites (switch at the top). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onOpenPost: () -> Unit,
    onOpenFavorite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    actions: PostActionsViewModel = hiltViewModel(),
    favoritesViewModel: FavoritesViewModel = hiltViewModel(),
) {
    var showFavorites by rememberSaveable { mutableStateOf(false) }
    val favoriteCount by favoritesViewModel.count.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
            SegmentedButton(
                selected = !showFavorites,
                onClick = { showFavorites = false },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) { Text("Feed") }
            SegmentedButton(
                selected = showFavorites,
                onClick = { showFavorites = true },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text("Favorites ($favoriteCount)") }
        }
        if (showFavorites) {
            FavoritesContent(favoritesViewModel, actions, onOpenFavorite, onOpenSettings)
        } else {
            FeedContent(hiltViewModel(), actions, onOpenPost, onOpenSettings)
        }
    }
    PostActionsSheet(actions, onOpenSearch)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedContent(
    viewModel: FeedViewModel,
    actions: PostActionsViewModel,
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Pull down to generate a new feed query. The grid's own spinner shows loading, so the pull indicator just bounces back.
    PullToRefreshBox(isRefreshing = false, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
        PagedGridContent(
            state = state,
            onPageSelected = viewModel::goToPage,
            onPostClick = { index ->
                viewModel.openPost(index)
                onOpenPost()
            },
            onPostLongClick = actions::open,
            onRetry = viewModel::retry,
            onFocusConsumed = viewModel::consumeFocus,
            onOpenSettings = onOpenSettings,
            emptyText = "Nothing found for this mix of tags. Pull down or tap ↻ for a new one.",
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val feedTags = state.query.split(' ').filter { it.isNotBlank() }
                    if (feedTags.isEmpty()) {
                        Text(
                            text = if (state.loading && state.result == null) "building feed…" else "feed: latest posts",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        // Each tag of the current feed query. Tap or hold one for Favorite tag / Block tag.
                        val tagActions = actions.tagMenuActions()
                        Row(
                            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("feed:", style = MaterialTheme.typography.labelLarge)
                            feedTags.forEach { tag ->
                                TagWithMenu(tag, tagActions, onClick = null) { clickModifier ->
                                    Text(
                                        if (tag in tagActions.favorites) "★ $tag" else tag,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.small)
                                            .then(clickModifier)
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "New feed")
                    }
                    GridMiniPageSelector(state, viewModel::goToPage)
                }
                if (!state.loading && state.result != null && state.query.isBlank()) {
                    Text(
                        "Your feed is still learning. Search for things or open posts, or set override tags in Settings → Feed.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesContent(
    viewModel: FavoritesViewModel,
    actions: PostActionsViewModel,
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PagedGridContent(
        state = state,
        onPageSelected = viewModel::goToPage,
        onPostClick = { index ->
            viewModel.openPost(index)
            onOpenPost()
        },
        onPostLongClick = actions::open,
        onRetry = {},
        onFocusConsumed = viewModel::consumeFocus,
        onOpenSettings = onOpenSettings,
        emptyText = "No favorite posts yet. Long-press a post and choose Favorite.",
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("saved posts", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            GridMiniPageSelector(state, viewModel::goToPage)
        }
    }
}
