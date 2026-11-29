package com.doom34.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.doom34.app.ui.browse.BrowseSource
import kotlinx.serialization.Serializable

/** The four tabs, shown as pages of one swipeable HorizontalPager (see MainTabs). */
@Serializable object MainRoute

/** Full-screen viewer. The posts come from BrowseSessionStore under [source]. */
@Serializable data class ScrollRoute(val source: BrowseSource)

/** Bottom bar / side rail tabs, in page order (left to right). The ordinal is the pager page. */
enum class TopLevelTab(val icon: ImageVector, val label: String) {
    SEARCH(Icons.Filled.Search, "Search"),
    FEED(Icons.Filled.Star, "Feed"),
    RANDOM(Icons.Filled.Casino, "Random"),
    SETTINGS(Icons.Filled.Settings, "Settings"),
}
