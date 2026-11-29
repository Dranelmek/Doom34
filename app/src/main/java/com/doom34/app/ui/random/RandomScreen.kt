package com.doom34.app.ui.random

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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

@Composable
fun RandomScreen(
    onOpenPost: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: RandomViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fromFavorites by viewModel.fromFavorites.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val tag = state.query
    val isFavorite = tag.isNotBlank() && tag in favorites

    PagedGridContent(
        state = state,
        onPageSelected = viewModel::goToPage,
        onPostClick = { index ->
            viewModel.openPost(index)
            onOpenPost()
        },
        onRetry = viewModel::retry,
        onOpenSettings = onOpenSettings,
        emptyText = "No posts for this tag. Roll again with 🎲.",
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
            // Row 1: a re-roll button, the tag, and its favorite star.
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::roll) {
                    Icon(Icons.Filled.Casino, contentDescription = "Roll a new tag")
                }
                Text(
                    text = if (tag.isBlank()) "rolling…" else tag,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                IconButton(onClick = viewModel::toggleFavorite, enabled = tag.isNotBlank()) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            // Row 2: the "from favorites" toggle and the quick page selector.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = fromFavorites,
                    onCheckedChange = viewModel::setFromFavorites,
                    enabled = favorites.isNotEmpty() || fromFavorites,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (favorites.isEmpty()) "from favorites (star a tag first)" else "from favorites (${favorites.size})",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                GridMiniPageSelector(state, viewModel::goToPage)
            }
        }
    }
}
