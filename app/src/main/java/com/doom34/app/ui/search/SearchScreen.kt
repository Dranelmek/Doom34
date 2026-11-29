package com.doom34.app.ui.search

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.ui.components.ClassicSearchBox
import com.doom34.app.ui.components.FullPageSelector
import com.doom34.app.ui.components.MiniPageSelector
import com.doom34.app.ui.components.PostGrid
import com.doom34.app.ui.components.TopSearchBar
import com.doom34.app.ui.settings.SettingsViewModel

@Composable
fun SearchScreen(
    onOpenPost: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val input by viewModel.input.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle(AppSettings())
    val result = state.result

    if (result == null && !state.loading && state.error == null) {
        ClassicSearchBox(query = input, onQueryChange = viewModel::onInputChange, onSearch = viewModel::submit)
        return
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(result?.page, state.query) { gridState.scrollToItem(0) }

    Column(Modifier.fillMaxSize()) {
        TopSearchBar(query = input, onQueryChange = viewModel::onInputChange, onGo = viewModel::submit) {
            MiniPageSelector(
                page = state.page,
                hasPrevious = result?.hasPrevious == true,
                hasNext = result?.hasNext == true,
                onPrevious = { viewModel.goToPage(state.page - 1) },
                onNext = { viewModel.goToPage(state.page + 1) },
            )
        }
        Box(Modifier.weight(1f).fillMaxSize()) {
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> Text(
                    "Error: ${state.error}",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                )
                result != null && result.posts.isEmpty() -> Text("No results.", Modifier.align(Alignment.Center))
                result != null -> PostGrid(
                    posts = result.posts,
                    columns = settings.gridColumns,
                    state = gridState,
                    onPostClick = { index ->
                        viewModel.openPost(index)
                        onOpenPost()
                    },
                    footer = {
                        FullPageSelector(
                            page = result.page,
                            totalPages = result.totalPages,
                            onPageSelected = viewModel::goToPage,
                        )
                    },
                )
            }
        }
    }
}
