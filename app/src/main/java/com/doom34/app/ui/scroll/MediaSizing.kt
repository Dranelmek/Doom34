package com.doom34.app.ui.scroll

import kotlin.math.min

/**
 * How wide to show a post in scroll mode, given the viewport ([maxWidth] × [maxHeight], any unit). Pure, so it can be unit-tested.
 *
 * - Videos are always fitted inside the screen ("contain"), so a 16:9 video in landscape fills it without being cropped.
 * - Portrait images: full width. Tall images scroll, which is the main reading mode.
 * - Landscape, normal images: fitted inside the screen. Full width would make a portrait picture 3–4 screens tall.
 * - Landscape, very tall images (comics, long strips): a centered column as wide as the screen is high, scrolled vertically.
 */
fun mediaDisplayWidth(
    maxWidth: Float,
    maxHeight: Float,
    widthOverHeight: Float,
    isVideo: Boolean,
    landscape: Boolean,
): Float {
    val contain = min(maxWidth, maxHeight * widthOverHeight)
    return when {
        isVideo -> contain
        !landscape -> maxWidth
        widthOverHeight >= TALL_MEDIA_RATIO -> contain
        else -> min(maxWidth, maxHeight)
    }
}

/** Width/height below this (taller than 2:1) counts as a long, scroll-to-read image. */
const val TALL_MEDIA_RATIO = 0.5f
