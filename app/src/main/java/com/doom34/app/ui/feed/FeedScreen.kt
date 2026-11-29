package com.doom34.app.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.doom34.app.ui.components.GridMiniPageSelector
import com.doom34.app.ui.components.PagedGridContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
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
            onRetry = viewModel::retry,
            onOpenSettings = onOpenSettings,
            emptyText = "Nothing found for this mix of tags. Pull down or tap ↻ for a new one.",
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when {
                            state.loading && state.result == null -> "building feed…"
                            state.query.isBlank() -> "feed: latest posts"
                            else -> "feed: ${state.query}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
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
