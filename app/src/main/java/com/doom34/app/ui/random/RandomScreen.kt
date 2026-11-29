package com.doom34.app.ui.random

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.ui.actions.PostActionsSheet
import com.doom34.app.ui.actions.PostActionsViewModel
import com.doom34.app.ui.browse.GridUiState
import com.doom34.app.ui.components.GridMiniPageSelector
import com.doom34.app.ui.components.PagedGridContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RandomScreen(
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: RandomViewModel = hiltViewModel(),
    actions: PostActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fromFavorites by viewModel.fromFavorites.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    // Pull down to roll a new tag, like refreshing the Feed. The grid's own spinner shows loading.
    PullToRefreshBox(isRefreshing = false, onRefresh = viewModel::roll, modifier = Modifier.fillMaxSize()) {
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
            emptyText = "No posts for this tag. Pull down or roll again with 🎲.",
        ) {
            RandomHeader(
                state = state,
                favorites = favorites,
                fromFavorites = fromFavorites,
                onRoll = viewModel::roll,
                onToggleFavorite = viewModel::toggleFavorite,
                onFromFavoritesChange = viewModel::setFromFavorites,
                onPageSelected = viewModel::goToPage,
            )
        }
    }
    PostActionsSheet(actions, onOpenSearch)
}

@Composable
private fun RandomHeader(
    state: GridUiState,
    favorites: List<String>,
    fromFavorites: Boolean,
    onRoll: () -> Unit,
    onToggleFavorite: () -> Unit,
    onFromFavoritesChange: (Boolean) -> Unit,
    onPageSelected: (Int) -> Unit,
) {
    val tag = state.query
    val isFavorite = tag.isNotBlank() && tag in favorites
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        // Row 1: a re-roll button, the tag, and its favorite star.
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRoll) {
                Icon(Icons.Filled.Casino, contentDescription = "Roll a new tag")
            }
            Text(
                text = if (tag.isBlank()) "rolling…" else tag,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            IconButton(onClick = onToggleFavorite, enabled = tag.isNotBlank()) {
                Icon(
                    if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        // Row 2: the "from favorites" toggle and the quick page selector.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = fromFavorites,
                onCheckedChange = onFromFavoritesChange,
                enabled = favorites.isNotEmpty() || fromFavorites,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (favorites.isEmpty()) "from favorites (star a tag first)" else "from favorites (${favorites.size})",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            GridMiniPageSelector(state, onPageSelected)
        }
    }
}
