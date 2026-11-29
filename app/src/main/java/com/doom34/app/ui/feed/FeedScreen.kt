package com.doom34.app.ui.feed

import androidx.compose.runtime.Composable
import com.doom34.app.ui.components.PlaceholderScreen

/**
 * TODO(feed): FeedViewModel that
 *  - builds the query with FeedQueryGenerator.generate(userDataRepository.data.value),
 *  - loads it with PostRepository, using a GridUiState like SearchViewModel,
 *  - generates a new query on pull-to-refresh or the refresh button,
 *  - shows the current query small above the grid, with MiniPageSelector on the right and FullPageSelector below,
 *  - writes a BrowseSession(source = FEED) before opening scroll mode.
 */
@Composable
fun FeedScreen() {
    PlaceholderScreen(
        title = "Feed",
        body = "A feed built from your searches, opened posts and override tags. Not built yet.",
    )
}
