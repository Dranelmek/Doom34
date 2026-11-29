package com.doom34.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.doom34.app.data.model.Post
import java.util.Objects
import com.doom34.app.ui.gridColumns
import com.doom34.app.ui.browse.GridUiState

/**
 * The body every grid tab shares: [header] on top, then a spinner, an error panel, an empty message,
 * or the post grid with the full page selector below it.
 */
@Composable
fun PagedGridContent(
    state: GridUiState,
    onPageSelected: (Int) -> Unit,
    onPostClick: (Int) -> Unit,
    onPostLongClick: (Post) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onFocusConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    emptyText: String = "No results.",
    header: @Composable () -> Unit,
) {
    val columns = gridColumns()
    val gridState = rememberLazyGridState()
    val result = state.result
    // Where the grid scrolls:
    // - back from scroll mode: to the post you were viewing (state.focusPostId), then the focus is cleared;
    // - a different page or results: to the top;
    // - otherwise, such as coming back with the same results: it stays where it was.
    // "Different" compares the content, not object identity, because some screens rebuild an equal result.
    var shownResult by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(result, state.focusPostId, state.loading) {
        if (state.loading) return@LaunchedEffect
        val r = result ?: return@LaunchedEffect
        val key = Objects.hash(r.page, r.posts.size, r.posts.firstOrNull()?.id, r.posts.lastOrNull()?.id)
        val focusIndex = state.focusPostId?.let { id -> r.posts.indexOfFirst { it.id == id } } ?: -1
        when {
            focusIndex >= 0 -> gridState.scrollToItem(focusIndex)
            key != shownResult -> gridState.scrollToItem(0)
        }
        shownResult = key
        if (state.focusPostId != null) onFocusConsumed()
    }

    Column(modifier.fillMaxSize()) {
        header()
        Box(Modifier.weight(1f).fillMaxSize()) {
            val error = state.error
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> ErrorPanel(
                    error = error,
                    onRetry = onRetry,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.align(Alignment.Center),
                )
                result == null -> Unit
                result.posts.isEmpty() -> Text(
                    emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
                else -> PostGrid(
                    posts = result.posts,
                    columns = columns,
                    state = gridState,
                    onPostClick = onPostClick,
                    onPostLongClick = { index -> result.posts.getOrNull(index)?.let(onPostLongClick) },
                    footer = {
                        FullPageSelector(
                            page = result.page,
                            totalPages = result.totalPages,
                            onPageSelected = onPageSelected,
                        )
                    },
                )
            }
        }
    }
}

/** The `<| 1 |>` selector wired to a [GridUiState]. */
@Composable
fun GridMiniPageSelector(state: GridUiState, onPageSelected: (Int) -> Unit) {
    val totalPages = state.result?.totalPages ?: 0
    MiniPageSelector(
        page = state.page,
        hasPrevious = state.page > 0 && !state.loading,
        hasNext = state.page + 1 < totalPages && !state.loading,
        onPrevious = { onPageSelected(state.page - 1) },
        onNext = { onPageSelected(state.page + 1) },
    )
}
