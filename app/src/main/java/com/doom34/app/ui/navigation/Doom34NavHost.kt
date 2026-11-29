package com.doom34.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.doom34.app.ui.isLandscape
import com.doom34.app.ui.scroll.ScrollModeScreen
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Two destinations: [MainRoute] (the four tabs as a swipeable pager, see MainTabs) and [ScrollRoute] (the viewer).
 * The tab PagerState lives here, outside the NavHost, so the bottom bar or rail can read it, and it survives trips into scroll mode.
 */
@Composable
fun Doom34NavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val inScrollMode = backStackEntry?.destination?.hasRoute(ScrollRoute::class) == true

    val pagerState = rememberPagerState { TopLevelTab.entries.size }
    val scope = rememberCoroutineScope()
    // A tab to switch to once the tabs are visible again (set by scroll mode before it closes).
    var pendingTab by remember { mutableStateOf<TopLevelTab?>(null) }
    val goToTab = tabSwitcher(pagerState) { block -> scope.launch { block() } }

    val landscape = isLandscape()
    val showBars = !inScrollMode
    val selectedTab = TopLevelTab.entries[pagerState.currentPage]

    Scaffold(
        // safeDrawing also keeps content out of the camera cutout in landscape.
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            // Portrait: Instagram-style icon-only bottom bar.
            if (showBars && !landscape) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    TopLevelTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = { goToTab(tab) },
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
            // Landscape: a side rail, so the screen's height goes to content.
            if (showBars && landscape) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    windowInsets = WindowInsets(0), // Insets are already applied by the Scaffold padding.
                ) {
                    Spacer(Modifier.weight(1f))
                    TopLevelTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = tab == selectedTab,
                            onClick = { goToTab(tab) },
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
                NavHost(navController = navController, startDestination = MainRoute) {
                    composable<MainRoute> {
                        MainTabs(
                            pagerState = pagerState,
                            pendingTab = pendingTab,
                            onPendingTabShown = { pendingTab = null },
                            goToTab = goToTab,
                            openScroll = { source -> navController.navigate(ScrollRoute(source)) },
                        )
                    }
                    composable<ScrollRoute> {
                        ScrollModeScreen(
                            onBack = { navController.popBackStack() },
                            onOpenSearch = {
                                navController.popBackStack()
                                pendingTab = TopLevelTab.SEARCH
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Switching tabs: slide to a neighbouring tab, but jump straight to one further away. Sliding past pages would compose
 * them, so passing through Random on the way to Settings would roll a tag and load posts for nothing.
 */
internal fun tabSwitcher(pagerState: PagerState, launch: (suspend () -> Unit) -> Unit): (TopLevelTab) -> Unit = { tab ->
    launch {
        if (abs(tab.ordinal - pagerState.currentPage) == 1) {
            pagerState.animateScrollToPage(tab.ordinal)
        } else {
            pagerState.scrollToPage(tab.ordinal)
        }
    }
}
