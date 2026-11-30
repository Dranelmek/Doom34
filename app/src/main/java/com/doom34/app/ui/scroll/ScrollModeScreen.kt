package com.doom34.app.ui.scroll

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import com.doom34.app.ui.isLandscape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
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
import com.doom34.app.ui.actions.PostActionsSheet
import com.doom34.app.ui.actions.PostActionsViewModel
import com.doom34.app.ui.actions.tagMenuActions
import com.doom34.app.ui.components.TagMenuActions
import com.doom34.app.ui.components.TagWithMenu
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Scroll mode, the main viewer. Media is fit to the screen width, and tall images scroll.
 *
 * - **Default (pager):** one post per page. When you reach the bottom of a tall image, swiping further moves to
 *   the next post, and swiping down at the top moves to the previous one. This comes from Pager's nested scrolling:
 *   the page's own scroll consumes the drag first, and whatever is left over moves the pager. With "Show tags" on,
 *   the tags sit below the media, inside the page's scroll.
 * - **Infinite scroll (setting):** one continuous column of posts with a thin divider between them.
 *
 * Long-press the media, or tap ⋮, for the post menu (PostActionsSheet). Tapping a tag searches it in the Search tab.
 */
@Composable
fun ScrollModeScreen(
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: ScrollModeViewModel = hiltViewModel(),
    actions: PostActionsViewModel = hiltViewModel(),
) {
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
    val settings = LocalAppSettings.current

    CompositionLocalProvider(LocalLargeImages provides viewModel.largeImages) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val currentIndex = if (settings.infiniteScroll) {
            InfiniteViewer(state, viewModel::onCurrentIndexChanged, onLongPress = actions::open)
        } else {
            PagedViewer(
                state = state,
                showTags = settings.showTagsInScroll,
                tagActions = actions.tagMenuActions(),
                onCurrent = viewModel::onCurrentIndexChanged,
                onLongPress = actions::open,
                onTag = actions::searchTag,
                onBack = onBack,
            )
        }
        PreloadAhead(state.items.map { it.post }, currentIndex)
        TopOverlay(
            state = state,
            currentIndex = currentIndex,
            onBack = onBack,
            onMenu = { state.items.getOrNull(currentIndex)?.let { actions.open(it.post) } },
        )
    }
    }
    PostActionsSheet(actions, onOpenSearch)
}

/** Returns the index of the current post. */
@Composable
private fun PagedViewer(
    state: ScrollUiState,
    showTags: Boolean,
    tagActions: TagMenuActions,
    onCurrent: (Int) -> Unit,
    onLongPress: (Post) -> Unit,
    onTag: (String) -> Unit,
    onBack: () -> Unit,
): Int {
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
        val post = state.items[index].post
        FullScreenPost(
            post = post,
            isCurrent = pagerState.settledPage == index,
            showTags = showTags,
            tagActions = tagActions,
            onLongPress = { onLongPress(post) },
            onTag = onTag,
            onBack = onBack,
        )
    }
    return pagerState.settledPage
}

/** Returns the index of the current post (the topmost one visible). */
@Composable
private fun InfiniteViewer(state: ScrollUiState, onCurrent: (Int) -> Unit, onLongPress: (Post) -> Unit): Int {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.startIndex)
    val current by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect(onCurrent)
    }
    val landscape = isLandscape()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportWidth = maxWidth.value
        val viewportHeight = maxHeight.value
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(state.items, key = { it.post.id }) { item ->
                val post = item.post
                val width = mediaDisplayWidth(viewportWidth, viewportHeight, post.widthOverHeight, post.isVideo, landscape).dp
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    PostMedia(
                        post = post,
                        play = state.items.getOrNull(current)?.post?.id == post.id,
                        onLongPress = { onLongPress(post) },
                        modifier = Modifier.width(width).aspectRatio(post.widthOverHeight),
                        zoom = rememberZoomState(),
                        clip = true,
                    )
                    HorizontalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.outline)
                }
            }
            if (state.loadingNext) {
                item { LoadingRow() }
            }
        }
    }
    return current
}

/**
 * One post filling a pager page. Short media is centered on screen. Tall media scrolls at full width.
 * With [showTags], the tags follow below the media (scroll down to reach them, then keep going to the next post).
 * Tapping the black area around the media goes back. The media and tags handle their own taps, so those don't count.
 */
@Composable
private fun FullScreenPost(
    post: Post,
    isCurrent: Boolean,
    showTags: Boolean,
    tagActions: TagMenuActions,
    onLongPress: () -> Unit,
    onTag: (String) -> Unit,
    onBack: () -> Unit,
) {
    val landscape = isLandscape()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        val mediaWidth = mediaDisplayWidth(maxWidth.value, maxHeight.value, post.widthOverHeight, post.isVideo, landscape).dp
        val fitsOnScreen = mediaWidth / post.widthOverHeight <= maxHeight
        val mediaModifier = Modifier.width(mediaWidth).aspectRatio(post.widthOverHeight)
        // Tap detection doesn't block drags (a drag cancels the tap), so scrolling and paging still work.
        val tapToGoBack = Modifier.pointerInput(onBack) { detectTapGestures(onTap = { onBack() }) }
        // Each page has its own zoom, reset when the post stops being the current one.
        val zoom = rememberZoomState()
        LaunchedEffect(isCurrent) { if (!isCurrent) zoom.reset() }
        if (fitsOnScreen && !showTags) {
            Box(Modifier.fillMaxSize().then(tapToGoBack), contentAlignment = Alignment.Center) {
                PostMedia(post, play = isCurrent, onLongPress = onLongPress, modifier = mediaModifier, zoom = zoom)
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // At least one screen tall, so short media stays centered and the tags start below the fold.
                Box(
                    Modifier.fillMaxWidth().heightIn(min = screenHeight).then(tapToGoBack),
                    contentAlignment = Alignment.Center,
                ) {
                    PostMedia(post, play = isCurrent, onLongPress = onLongPress, modifier = mediaModifier, zoom = zoom)
                }
                if (showTags) PostTags(post.tags, tagActions, onTag)
            }
        }
    }
}

/**
 * Image or video. Images support pinch-to-zoom and double-tap zoom (see Zoom.kt). With [clip], the zoomed image stays
 * inside its frame, which infinite mode needs so it doesn't draw over its neighbours.
 */
@Composable
private fun PostMedia(
    post: Post,
    play: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier,
    zoom: ZoomState,
    clip: Boolean = false,
) {
    if (post.isVideo) {
        // The video player handles its own touches, so long-press and zoom don't reach here. Use the ⋮ button for the menu.
        VideoPlayer(url = post.fileUrl, play = play, modifier = modifier)
    } else {
        val scope = rememberCoroutineScope() // runs the double-tap zoom animation
        val imageModifier = modifier
            .then(if (clip) Modifier.clipToBounds() else Modifier)
            .pinchToZoom(zoom)
            .pointerInput(post.id, zoom) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onDoubleTap = { position -> zoom.toggleAt(position, size, scope) },
                )
            }
        // Long strips: full-quality tiled original (see TallImage). Normal images and GIFs: the regular loader.
        val largeImages = LocalLargeImages.current
        var tiledFailed by remember(post.id) { mutableStateOf(false) }
        if (largeImages != null && post.isTallStrip && !tiledFailed) {
            TallImage(
                url = post.fileUrl,
                cache = largeImages,
                onFailed = { tiledFailed = true },
                modifier = imageModifier,
            )
        } else {
            AsyncImage(
                model = post.displayUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = imageModifier,
            )
        }
    }
}

/** Long strips (taller than 2:1, not GIFs) get the tiled full-quality viewer. */
private val Post.isTallStrip: Boolean get() = !isGif && widthOverHeight < TALL_MEDIA_RATIO

/**
 * The post's tags as small boxes. Tapping one searches it, and long-pressing opens Favorite tag / Block tag.
 * Favorite tags get a ★, and blocked ones are shown in the error colour.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostTags(tags: List<String>, tagActions: TagMenuActions, onTag: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.forEach { tag ->
            TagWithMenu(tag, tagActions, onClick = { onTag(tag) }) { clickModifier ->
                Text(
                    if (tag in tagActions.favorites) "★ $tag" else tag,
                    color = if (tagActions.isHidden(tag)) MaterialTheme.colorScheme.error else Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.35f), MaterialTheme.shapes.small)
                        .then(clickModifier)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun TopOverlay(state: ScrollUiState, currentIndex: Int, onBack: () -> Unit, onMenu: () -> Unit) {
    val item = state.items.getOrNull(currentIndex)
    val scrim = Modifier.background(Color.Black.copy(alpha = 0.45f), MaterialTheme.shapes.small)
    // safeDrawing: clear of the status bar when it's swiped in, and of the camera cutout (which is at the side in landscape).
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(4.dp)) {
        IconButton(onClick = onBack, modifier = scrim) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) {
            if (item != null && state.totalPages > 1) {
                Text(
                    "page ${item.page + 1}/${state.totalPages}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = scrim.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            IconButton(onClick = onMenu, modifier = Modifier.padding(start = 6.dp).then(scrim)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Post menu", tint = Color.White)
            }
        }
    }
}

/** Starts downloading the next few images, so they show instantly when you get to them. */
@Composable
private fun PreloadAhead(posts: List<Post>, currentIndex: Int, count: Int = 3) {
    val context = LocalContext.current
    val largeImages = LocalLargeImages.current
    LaunchedEffect(currentIndex, posts.size) {
        val loader = SingletonImageLoader.get(context)
        posts.drop(currentIndex + 1).take(count).filterNot { it.isVideo }.forEach { post ->
            if (largeImages != null && post.isTallStrip) {
                // Long strips are shown from the original file (TallImage), so fetch that instead of the sample.
                launch { runCatching { largeImages.get(post.fileUrl) } }
            } else {
                loader.enqueue(ImageRequest.Builder(context).data(post.displayUrl).build())
            }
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
