package com.doom34.app.ui.actions

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.data.model.Post
import com.doom34.app.ui.LocalAppLocked
import com.doom34.app.ui.components.TagMenuActions
import com.doom34.app.ui.components.TagWithMenu

/**
 * The long-press bottom sheet, plus handling of its one-off events (messages, opening a URL, going to Search).
 * Put it once in any screen that shows posts, and call `viewModel.open(post)` on long-press.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostActionsSheet(viewModel: PostActionsViewModel, onOpenSearch: () -> Unit) {
    val context = LocalContext.current
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val favorites by viewModel.favoritePostIds.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PostActionEvent.Message -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                is PostActionEvent.OpenUrl -> try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.url)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show()
                }
                PostActionEvent.OpenSearch -> onOpenSearch()
            }
        }
    }

    // Android 8–9 need the storage permission to save to Pictures/. Newer versions don't.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.download()
        else Toast.makeText(context, "Storage permission is needed to download", Toast.LENGTH_SHORT).show()
    }
    val download = {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else viewModel.download()
    }

    val state = sheet ?: return
    // The sheet is its own window and would sit above the lock screen, so close it while locked.
    if (LocalAppLocked.current) {
        LaunchedEffect(Unit) { viewModel.dismiss() }
        return
    }
    ModalBottomSheet(onDismissRequest = viewModel::dismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            if (state.showingTags) {
                TagList(
                    state = state,
                    tagActions = viewModel.tagMenuActions(),
                    onBack = { viewModel.open(state.post) },
                    onTag = viewModel::searchTag,
                )
            } else {
                Menu(
                    post = state.post,
                    isFavorite = state.post.id in favorites,
                    busy = state.busy,
                    onFavorite = viewModel::toggleFavorite,
                    onShowTags = { viewModel.showTags() },
                    onSearchArtist = viewModel::searchArtist,
                    onCopy = viewModel::copyImage,
                    onDownload = download,
                    onBrowser = viewModel::viewInBrowser,
                )
            }
        }
    }
}

@Composable
private fun Menu(
    post: Post,
    isFavorite: Boolean,
    busy: Boolean,
    onFavorite: () -> Unit,
    onShowTags: () -> Unit,
    onSearchArtist: () -> Unit,
    onCopy: () -> Unit,
    onDownload: () -> Unit,
    onBrowser: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("post #${post.id}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
    }
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
    MenuItem(
        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        if (isFavorite) "Remove from favorites" else "Favorite",
        enabled = !busy,
        onClick = onFavorite,
    )
    MenuItem(Icons.AutoMirrored.Filled.Label, "Show taglist (${post.tags.size})", enabled = !busy, onClick = onShowTags)
    MenuItem(Icons.Filled.Brush, "Search artist", enabled = !busy, onClick = onSearchArtist)
    if (!post.isVideo) MenuItem(Icons.Filled.ContentCopy, "Copy image", enabled = !busy, onClick = onCopy)
    MenuItem(Icons.Filled.Download, if (post.isVideo) "Download video" else "Download image", enabled = !busy, onClick = onDownload)
    MenuItem(Icons.AutoMirrored.Filled.OpenInNew, "View in browser", enabled = !busy, onClick = onBrowser)
}

@Composable
private fun MenuItem(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagList(
    state: PostSheetState,
    tagActions: TagMenuActions,
    onBack: () -> Unit,
    onTag: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to menu") }
        Text("tags · tap to search, hold for more", style = MaterialTheme.typography.titleMedium)
    }
    state.tagsNote?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(6.dp))
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.post.tags.forEach { tag ->
            TagWithMenu(tag, tagActions, onClick = { onTag(tag) }) { clickModifier ->
                Text(
                    tag,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (tag in tagActions.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                        .then(clickModifier)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
    }
}
