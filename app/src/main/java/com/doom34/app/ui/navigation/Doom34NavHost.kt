package com.doom34.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.isLandscape
import com.doom34.app.ui.feed.FeedScreen
import com.doom34.app.ui.random.RandomScreen
import com.doom34.app.ui.scroll.ScrollModeScreen
import com.doom34.app.ui.search.SearchScreen
import com.doom34.app.ui.settings.SettingsScreen

@Composable
fun Doom34NavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val inScrollMode = destination?.hasRoute(ScrollRoute::class) == true
    val openScroll: (BrowseSource) -> Unit = { navController.navigate(ScrollRoute(it)) }
    val openTab: (TopLevelTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSelected: (TopLevelTab) -> Boolean = { tab ->
        destination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
    }
    // Portrait: Instagram-style icon-only bottom bar. Landscape: a side rail, so the screen's height goes to content.
    val landscape = isLandscape()
    val showBars = !inScrollMode

    Scaffold(
        // safeDrawing also keeps content out of the camera cutout in landscape.
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBars && !landscape) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    TopLevelTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = isSelected(tab),
                            onClick = { openTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            alwaysShowLabel = false,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        // Scroll mode is full-screen (immersive), so it gets no bar padding.
        // The NavHost keeps the same position in the tree whether or not the rail is shown, so rotating doesn't reset screens.
        Row(if (inScrollMode) Modifier else Modifier.padding(padding)) {
            if (showBars && landscape) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    windowInsets = WindowInsets(0), // Insets are already applied by the Scaffold padding.
                ) {
                    Spacer(Modifier.weight(1f))
                    TopLevelTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = isSelected(tab),
                            onClick = { openTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            alwaysShowLabel = false,
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Box(Modifier.weight(1f)) {
            NavHost(navController = navController, startDestination = SearchRoute) {
                composable<SearchRoute> {
                    SearchScreen(
                        onOpenPost = { openScroll(BrowseSource.SEARCH) },
                        onOpenSettings = { openTab(TopLevelTab.SETTINGS) },
                    )
                }
                composable<FeedRoute> {
                    FeedScreen(
                        onOpenPost = { openScroll(BrowseSource.FEED) },
                        onOpenFavorite = { openScroll(BrowseSource.FAVORITES) },
                        onOpenSettings = { openTab(TopLevelTab.SETTINGS) },
                        onOpenSearch = { openTab(TopLevelTab.SEARCH) },
                    )
                }
                composable<RandomRoute> {
                    RandomScreen(
                        onOpenPost = { openScroll(BrowseSource.RANDOM) },
                        onOpenSettings = { openTab(TopLevelTab.SETTINGS) },
                        onOpenSearch = { openTab(TopLevelTab.SEARCH) },
                    )
                }
                composable<SettingsRoute> { SettingsScreen() }
                composable<ScrollRoute> {
                    ScrollModeScreen(
                        onBack = { navController.popBackStack() },
                        // Leave scroll mode first, so the tab it came from doesn't reopen in scroll mode later.
                        onOpenSearch = {
                            navController.popBackStack()
                            openTab(TopLevelTab.SEARCH)
                        },
                    )
                }
            }
            }
        }
    }
}
