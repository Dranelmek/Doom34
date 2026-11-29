package com.doom34.app.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.ui.LocalAppSettings
import com.doom34.app.ui.actions.PostActionsSheet
import com.doom34.app.ui.actions.PostActionsViewModel
import com.doom34.app.ui.components.ClassicSearchBox
import com.doom34.app.ui.components.CredentialsHint
import com.doom34.app.ui.components.GridMiniPageSelector
import com.doom34.app.ui.components.PagedGridContent
import com.doom34.app.ui.components.SuggestionCallbacks
import com.doom34.app.ui.components.TopSearchBar

@Composable
fun SearchScreen(
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    actions: PostActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val input by viewModel.input.collectAsStateWithLifecycle()
    val suggestionList by viewModel.suggestions.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val suggestions = SuggestionCallbacks(
        suggestions = suggestionList,
        onPick = viewModel::applySuggestion,
        onDismiss = viewModel::dismissSuggestions,
    )

    // Before the first search, show the website-style search box.
    if (state.result == null && !state.loading && state.error == null) {
        ClassicSearchBox(
            query = input,
            onQueryChange = viewModel::onInputChange,
            onSearch = viewModel::submit,
            suggestions = suggestions,
        ) {
            if (settings.userId.isBlank() || settings.apiKey.isBlank()) CredentialsHint(onOpenSettings)
        }
        return
    }

    PagedGridContent(
        state = state,
        onPageSelected = viewModel::goToPage,
        onPostClick = { index ->
            viewModel.openPost(index)
            onOpenPost()
        },
        onPostLongClick = actions::open,
        onRetry = viewModel::retry,
        onOpenSettings = onOpenSettings,
        onFocusConsumed = viewModel::consumeFocus,
    ) {
        TopSearchBar(
            query = input,
            onQueryChange = viewModel::onInputChange,
            onGo = viewModel::submit,
            suggestions = suggestions,
        ) {
            GridMiniPageSelector(state, viewModel::goToPage)
        }
    }
    // Already on Search: SearchViewModel picks up the requested query itself, so no navigation is needed.
    PostActionsSheet(actions, onOpenSearch = {})
}
