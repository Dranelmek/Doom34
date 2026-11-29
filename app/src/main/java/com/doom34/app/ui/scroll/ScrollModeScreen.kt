package com.doom34.app.ui.scroll

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.doom34.app.data.model.Post
import com.doom34.app.ui.LocalAppSettings
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Scroll mode, the main viewer. Media is fit to the screen width, and tall images scroll.
 *
 * - **Default (pager):** one post per page. When you reach the bottom of a tall image, swiping further moves to
 *   the next post, and swiping down at the top moves to the previous one. This comes from Pager's nested scrolling:
 *   the image's own scroll consumes the drag first, and whatever is left over moves the pager.
 * - **Infinite scroll (setting):** one continuous column of posts with a thin divider between them.
 *
 * Both load the next or previous API page near either end (see ScrollModeViewModel).
 */
@Composable
fun ScrollModeScreen(onBack: () -> Unit, viewModel: ScrollModeViewModel = hiltViewModel()) {
    if (!viewModel.hasSession) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.items.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    HideSystemBars()

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val currentIndex = if (LocalAppSettings.current.infiniteScroll) {
            InfiniteViewer(state, viewModel::onCurrentIndexChanged)
        } else {
            PagedViewer(state, viewModel::onCurrentIndexChanged)
        }
        PreloadAhead(state.items.map { it.post }, currentIndex)
        TopOverlay(state, currentIndex, onBack)
    }
}

/** Returns the index of the current post. */
@Composable
private fun PagedViewer(state: ScrollUiState, onCurrent: (Int) -> Unit): Int {
    val pagerState = rememberPagerState(initialPage = state.startIndex) { state.items.size }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect(onCurrent)
    }
    VerticalPager(
        state = pagerState,
        key = { state.items[it].post.id },
        beyondViewportPageCount = 1,
        modifier = Modifier.fillMaxSize(),
    ) { index ->
        FullScreenPost(state.items[index].post, isCurrent = pagerState.settledPage == index)
    }
    return pagerState.settledPage
}

/** Returns the index of the current post (the topmost one visible). */
@Composable
private fun InfiniteViewer(state: ScrollUiState, onCurrent: (Int) -> Unit): Int {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.startIndex)
    val current by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect(onCurrent)
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(state.items, key = { it.post.id }) { item ->
            Column {
                PostMedia(
                    post = item.post,
                    play = state.items.getOrNull(current)?.post?.id == item.post.id,
                    modifier = Modifier.fillMaxWidth().aspectRatio(item.post.widthOverHeight),
                )
                HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.outline)
            }
        }
        if (state.loadingNext) {
            item { LoadingRow() }
        }
    }
    return current
}

/** One post filling the pager page: centered if it fits, otherwise scrollable at full width. */
@Composable
private fun FullScreenPost(post: Post, isCurrent: Boolean) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mediaHeight = maxWidth / post.widthOverHeight
        val mediaModifier = Modifier.fillMaxWidth().aspectRatio(post.widthOverHeight)
        if (post.isVideo || mediaHeight <= maxHeight) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PostMedia(post, play = isCurrent, modifier = mediaModifier)
            }
        } else {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                PostMedia(post, play = isCurrent, modifier = mediaModifier)
            }
        }
    }
}

@Composable
private fun PostMedia(post: Post, play: Boolean, modifier: Modifier) {
    if (post.isVideo) {
        VideoPlayer(url = post.fileUrl, play = play, modifier = modifier)
    } else {
        AsyncImage(
            model = post.displayUrl,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    }
}

@Composable
private fun LoadingRow() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun TopOverlay(state: ScrollUiState, currentIndex: Int, onBack: () -> Unit) {
    val item = state.items.getOrNull(currentIndex)
    Box(Modifier.fillMaxWidth().statusBarsPadding()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(4.dp).background(Color.Black.copy(alpha = 0.45f), MaterialTheme.shapes.small),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        if (item != null && state.totalPages > 0) {
            Text(
                "page ${item.page + 1}/${state.totalPages}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/** Starts downloading the next few images, so they show instantly when you get to them. */
@Composable
private fun PreloadAhead(posts: List<Post>, currentIndex: Int, count: Int = 3) {
    val context = LocalContext.current
    LaunchedEffect(currentIndex, posts.size) {
        val loader = SingletonImageLoader.get(context)
        posts.drop(currentIndex + 1).take(count).filterNot { it.isVideo }.forEach { post ->
            loader.enqueue(ImageRequest.Builder(context).data(post.displayUrl).build())
        }
    }
}

/** Immersive viewing: hides the status and navigation bars while in scroll mode. Swipe from an edge to show them briefly. */
@Composable
private fun HideSystemBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
