package com.doom34.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.doom34.app.ui.browse.BrowseSource
import kotlinx.serialization.Serializable

@Serializable object SearchRoute
@Serializable object FeedRoute
@Serializable object RandomRoute
@Serializable object SettingsRoute

/** Full-screen viewer. The posts come from BrowseSessionStore under [source]. */
@Serializable data class ScrollRoute(val source: BrowseSource)

/** Bottom bar tabs, in order from left to right. */
enum class TopLevelTab(val route: Any, val icon: ImageVector, val label: String) {
    SEARCH(SearchRoute, Icons.Filled.Search, "Search"),
    FEED(FeedRoute, Icons.Filled.Star, "Feed"),
    RANDOM(RandomRoute, Icons.Filled.Casino, "Random"),
    SETTINGS(SettingsRoute, Icons.Filled.Settings, "Settings"),
}
