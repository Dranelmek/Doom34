package com.doom34.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.doom34.app.ui.scroll.ZoomMath
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomMathTest {
    private val size = IntSize(1000, 2000)
    private val center = Offset(500f, 1000f)
    private val identity = ZoomMath.Transform(1f, Offset.Zero)

    /** Where a content point is drawn under transform [t]. */
    private fun drawn(p: Offset, t: ZoomMath.Transform) = center + (p - center) * t.scale + t.offset

    @Test
    fun `zooming around a point keeps that point under the fingers`() {
        val fingers = Offset(800f, 1500f)
        val t = ZoomMath.apply(identity, fingers, Offset.Zero, 2f, size)
        assertEquals(2f, t.scale, 0.0001f)
        val d = drawn(fingers, t)
        assertEquals(fingers.x, d.x, 0.01f)
        assertEquals(fingers.y, d.y, 0.01f)
    }

    @Test
    fun `scale is clamped between 1x and 5x`() {
        assertEquals(5f, ZoomMath.apply(identity, center, Offset.Zero, 20f, size).scale, 0.0001f)
        assertEquals(1f, ZoomMath.apply(identity, center, Offset.Zero, 0.1f, size).scale, 0.0001f)
    }

    @Test
    fun `panning can't reveal empty space beyond the edges`() {
        val zoomed = ZoomMath.Transform(2f, Offset.Zero)
        val t = ZoomMath.apply(zoomed, center, Offset(10_000f, -10_000f), 1f, size)
        assertEquals(500f, t.offset.x, 0.01f) // width * (2 - 1) / 2
        assertEquals(-1000f, t.offset.y, 0.01f) // height * (2 - 1) / 2
    }

    @Test
    fun `at normal size there is no pan`() {
        val t = ZoomMath.apply(identity, center, Offset(300f, 300f), 1f, size)
        assertEquals(Offset.Zero, t.offset)
    }
}
