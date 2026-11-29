package com.doom34.app.ui.scroll

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage

/**
 * Scroll mode: the main image viewer.
 *
 * Done so far: shows the tapped post fit to width, with vertical scrolling for tall images.
 *
 * TODO(scroll), see README "Scroll mode":
 *  - Default: VerticalPager, one post per page. Over-scrolling at the bottom edge of a tall image goes to the
 *    next post, and at the top edge to the previous one (a NestedScrollConnection that consumes leftover
 *    scroll once the inner scroll is at its end).
 *  - settings.infiniteScroll: one LazyColumn of width-fitted images with a thin divider between them.
 *  - Past the session's last or first post: load the next/previous API page for the same query.
 *  - Videos (post.isVideo): Media3 ExoPlayer. Pinch-to-zoom.
 *  - Call viewModel.onPostShown(index) whenever the current post changes.
 */
@Composable
fun ScrollModeScreen(onBack: () -> Unit, viewModel: ScrollModeViewModel = hiltViewModel()) {
    val session = viewModel.session
    if (session == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val post = session.posts.getOrNull(session.startIndex) ?: return
    LaunchedEffect(post.id) { viewModel.onPostShown(session.startIndex) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = post.displayUrl,
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .align(Alignment.Center),
        )
        IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Text(
            "${session.startIndex + 1} / ${session.posts.size}",
            color = Color.White,
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        )
    }
}
