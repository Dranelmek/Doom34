package com.doom34.app

import com.doom34.app.ui.scroll.mediaDisplayWidth
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaSizingTest {
    // A typical phone: 411 × 914 dp in portrait, 914 × 411 in landscape.
    private fun portrait(ratio: Float, video: Boolean = false) = mediaDisplayWidth(411f, 914f, ratio, video, landscape = false)
    private fun landscape(ratio: Float, video: Boolean = false) = mediaDisplayWidth(914f, 411f, ratio, video, landscape = true)

    @Test
    fun `16 by 9 video fills landscape width-limited or height-limited without cropping`() {
        val w = landscape(16f / 9f, video = true)
        assertEquals(411f * 16f / 9f, w, 0.01f) // Height-limited: the video's height equals the screen height.
    }

    @Test
    fun `16 by 9 video in portrait uses full width`() {
        assertEquals(411f, portrait(16f / 9f, video = true), 0.01f)
    }

    @Test
    fun `tall vertical video in portrait is contained, not cropped`() {
        // 9:21 video: full width would be taller than the screen, so it's limited by height instead.
        assertEquals(914f * 9f / 21f, portrait(9f / 21f, video = true), 0.01f)
    }

    @Test
    fun `portrait images always use full width so tall ones scroll`() {
        assertEquals(411f, portrait(0.2f), 0.01f)
        assertEquals(411f, portrait(0.75f), 0.01f)
    }

    @Test
    fun `normal image in landscape is contained`() {
        assertEquals(411f * 0.75f, landscape(0.75f), 0.01f)
    }

    @Test
    fun `very tall image in landscape becomes a screen-high-wide column`() {
        assertEquals(411f, landscape(0.3f), 0.01f)
    }
}
