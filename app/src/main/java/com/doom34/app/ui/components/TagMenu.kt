package com.doom34.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.doom34.app.ui.LocalAppLocked

/** What a tag's long-press menu needs: the current favorite and blocked tags, and how to toggle them. */
data class TagMenuActions(
    val favorites: Set<String>,
    val blocked: Set<String>,
    val onToggleFavorite: (String) -> Unit,
    val onToggleBlocked: (String) -> Unit,
)

/**
 * Wraps a tag's visual ([content] gets the click modifier to apply). Long-press opens a small menu with
 * "Favorite tag" and "Block tag". [onClick] is the tap action. If it's null, a tap opens the menu too.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagWithMenu(
    tag: String,
    actions: TagMenuActions,
    onClick: (() -> Unit)?,
    content: @Composable (Modifier) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val isFavorite = tag in actions.favorites
    val isBlocked = tag in actions.blocked
    Box {
        content(
            Modifier.combinedClickable(
                onClick = { if (onClick != null) onClick() else expanded = true },
                onLongClick = { expanded = true },
            )
        )
        // The menu is a popup window that would show above the lock screen, so it's hidden while locked.
        DropdownMenu(expanded = expanded && !LocalAppLocked.current, onDismissRequest = { expanded = false }) {
            Text(
                tag,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Unfavorite tag" else "Favorite tag") },
                leadingIcon = { Icon(if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder, null) },
                onClick = {
                    expanded = false
                    actions.onToggleFavorite(tag)
                },
            )
            DropdownMenuItem(
                text = { Text(if (isBlocked) "Unblock tag" else "Block tag") },
                leadingIcon = { Icon(Icons.Filled.Block, null) },
                onClick = {
                    expanded = false
                    actions.onToggleBlocked(tag)
                },
            )
        }
    }
}
