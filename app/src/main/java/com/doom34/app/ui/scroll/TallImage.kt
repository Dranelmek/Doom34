package com.doom34.app.ui.scroll

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.doom34.app.data.repo.LargeImageCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Provided by ScrollModeScreen. Without it (null), tall images fall back to the normal image loader. */
val LocalLargeImages = staticCompositionLocalOf<LargeImageCache?> { null }

/**
 * Full-quality viewer for tall images (long comic strips). A normal image load is capped at 4096 px per side and a GPU
 * texture at about 16k px, so a long strip would be shrunk to a few hundred pixels wide and look blurry. Instead, the
 * original file is downloaded and decoded in horizontal strips of about [CHUNK_PX] screen pixels with BitmapRegionDecoder,
 * each at (at least) screen resolution. Only strips within about a screen of the viewport are kept decoded, so memory
 * stays flat however long the image is.
 *
 * [modifier] sizes the whole image (width plus aspect ratio), exactly like the normal image. Zoom and long-press
 * modifiers apply to it as a whole. [onFailed] is called if the file can't be downloaded or decoded, so the caller can
 * fall back to the normal image.
 */
@Composable
fun TallImage(url: String, cache: LargeImageCache, onFailed: () -> Unit, modifier: Modifier) {
    var source by remember(url) { mutableStateOf<RegionSource?>(null) }
    LaunchedEffect(url) {
        val opened = try {
            RegionSource.open(cache.get(url))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        source = opened
        if (opened == null) {
            onFailed()
            return@LaunchedEffect
        }
        try {
            awaitCancellation()
        } finally {
            opened.close() // Left composition (or a new url): free the decoder.
        }
    }

    BoxWithConstraints(modifier.background(Color(0xFF111111))) {
        val src = source
        if (src == null) {
            CircularProgressIndicator(Modifier.size(28.dp).align(Alignment.TopCenter), color = Color.White)
            return@BoxWithConstraints
        }
        val widthPx = constraints.maxWidth.coerceAtLeast(1)
        val scale = widthPx.toFloat() / src.width // screen px per source px
        val chunkSourceHeight = (CHUNK_PX / scale).toInt().coerceAtLeast(1)
        // Never decode below screen resolution: the largest power-of-2 downsample that keeps width ≥ the screen width.
        val sampleSize = Integer.highestOneBit((src.width / widthPx).coerceAtLeast(1))
        val density = LocalDensity.current
        val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }

        Column(Modifier.fillMaxWidth()) {
            var top = 0
            while (top < src.height) {
                val bottom = (top + chunkSourceHeight).coerceAtMost(src.height)
                // Exact integer pixel heights from the cumulative edges, so the strips meet without hairline gaps.
                val heightPx = Math.round(bottom * scale) - Math.round(top * scale)
                Chunk(
                    source = src,
                    region = Rect(0, top, src.width, bottom),
                    sampleSize = sampleSize,
                    modifier = Modifier.fillMaxWidth().height(with(density) { heightPx.toDp() }),
                    keepRange = screenHeightPx,
                )
                top = bottom
            }
        }
    }
}

/** One strip. It decodes when it's within [keepRange] px of the window, and is released again when it scrolls further away. */
@Composable
private fun Chunk(source: RegionSource, region: Rect, sampleSize: Int, modifier: Modifier, keepRange: Float) {
    var near by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(near, source) {
        bitmap = if (near) source.decode(region, sampleSize)?.asImageBitmap() else null
    }
    Box(
        modifier.onGloballyPositioned { coords ->
            val top = coords.positionInWindow().y
            val bottom = top + coords.size.height
            near = bottom > -keepRange && top < keepRange * 2
        },
    ) {
        bitmap?.let { Image(it, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize()) }
    }
}

/** A BitmapRegionDecoder that's safe to use from several coroutines and to close while strips are still decoding. */
private class RegionSource(private val decoder: BitmapRegionDecoder) {
    private val lock = Mutex()
    private var closed = false
    val width: Int = decoder.width
    val height: Int = decoder.height

    suspend fun decode(region: Rect, sampleSize: Int): Bitmap? = withContext(Dispatchers.Default) {
        lock.withLock {
            if (closed) return@withLock null
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            runCatching { decoder.decodeRegion(region, options) }.getOrNull()
        }
    }

    /** Recycles under the same lock decode() uses, so it never frees the decoder in the middle of a decode. */
    fun close() {
        CLOSE_SCOPE.launch {
            lock.withLock {
                closed = true
                decoder.recycle()
            }
        }
    }

    companion object {
        private val CLOSE_SCOPE = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        @Suppress("DEPRECATION")
        suspend fun open(file: File): RegionSource? = withContext(Dispatchers.IO) {
            val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(file.path)
            } else {
                BitmapRegionDecoder.newInstance(file.path, false)
            }
            decoder?.let(::RegionSource)
        }
    }
}

/** Screen pixels per decoded strip. */
private const val CHUNK_PX = 1024f
