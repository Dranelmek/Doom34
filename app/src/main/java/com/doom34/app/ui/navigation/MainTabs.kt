package com.doom34.app.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.ui.browse.BrowseSource
import com.doom34.app.ui.components.HINT_DURATION_MS
import com.doom34.app.ui.components.TopHint
import com.doom34.app.ui.feed.FeedScreen
import com.doom34.app.ui.random.RandomScreen
import com.doom34.app.ui.search.SearchScreen
import com.doom34.app.ui.search.SearchViewModel
import com.doom34.app.ui.settings.SettingsScreen

/**
 * The four tabs as pages of a HorizontalPager: swipe left and right to switch, or use the bottom bar or rail.
 * Inner horizontal scrollers (such as the Feed's tag row) get the drag first, and the pager takes what's left.
 *
 * Back button:
 * - On any tab, back returns to Search, reset to the empty landing page.
 * - On the empty Search landing page, it shows "Tap again to exit". A second back within [HINT_DURATION_MS] closes the app.
 * Open sheets, menus and the keyboard still close first, because they handle back themselves before this does.
 *
 * Every page's ViewModels are scoped to the MainRoute entry, so they survive swiping and trips into scroll mode.
 * Screens that each have their own PostActionsViewModel use distinct keys, so tabs don't share one sheet.
 */
@Composable
fun MainTabs(
    pagerState: PagerState,
    pendingTab: TopLevelTab?,
    onPendingTabShown: () -> Unit,
    goToTab: (TopLevelTab) -> Unit,
    openScroll: (BrowseSource) -> Unit,
) {
    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            pagerState.scrollToPage(pendingTab.ordinal)
            onPendingTabShown()
        }
    }

    val searchViewModel: SearchViewModel = hiltViewModel()
    val searchAtLanding by searchViewModel.isAtLanding.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    var showExitHint by remember { mutableStateOf(false) }
    var lastBackAt by remember { mutableLongStateOf(0L) }

    BackHandler {
        val onSearch = pagerState.currentPage == TopLevelTab.SEARCH.ordinal
        if (!onSearch || !searchAtLanding) {
            searchViewModel.resetToLanding()
            goToTab(TopLevelTab.SEARCH)
        } else {
            val now = SystemClock.elapsedRealtime()
            if (now - lastBackAt < HINT_DURATION_MS) {
                activity?.finish()
            } else {
                lastBackAt = now
                showExitHint = true
            }
        }
    }

    val openSettings = { goToTab(TopLevelTab.SETTINGS) }
    val openSearch = { goToTab(TopLevelTab.SEARCH) }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            key = { TopLevelTab.entries[it].name },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (TopLevelTab.entries[page]) {
                TopLevelTab.SEARCH -> SearchScreen(
                    onOpenPost = { openScroll(BrowseSource.SEARCH) },
                    onOpenSettings = openSettings,
                    viewModel = searchViewModel,
                    actions = hiltViewModel(key = "actions_search"),
                )
                TopLevelTab.FEED -> FeedScreen(
                    onOpenPost = { openScroll(BrowseSource.FEED) },
                    onOpenFavorite = { openScroll(BrowseSource.FAVORITES) },
                    onOpenSettings = openSettings,
                    onOpenSearch = openSearch,
                    actions = hiltViewModel(key = "actions_feed"),
                )
                TopLevelTab.RANDOM -> RandomScreen(
                    onOpenPost = { openScroll(BrowseSource.RANDOM) },
                    onOpenSettings = openSettings,
                    onOpenSearch = openSearch,
                    actions = hiltViewModel(key = "actions_random"),
                )
                TopLevelTab.SETTINGS -> SettingsScreen()
            }
        }
        TopHint(
            text = "Tap again to exit",
            visible = showExitHint,
            onHidden = { showExitHint = false },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
