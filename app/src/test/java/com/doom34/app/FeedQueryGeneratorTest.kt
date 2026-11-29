package com.doom34.app

import com.doom34.app.data.feed.FeedQueryGenerator
import com.doom34.app.data.repo.UserData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FeedQueryGeneratorTest {

    @Test
    fun `empty data gives empty query`() {
        assertEquals(emptyList<String>(), FeedQueryGenerator.generate(UserData(), Random(1)))
    }

    @Test
    fun `query has 1 to 3 distinct tags`() {
        val data = UserData(tagWeights = (1..20).associate { "tag$it" to it.toDouble() })
        val random = Random(42)
        repeat(500) {
            val q = FeedQueryGenerator.generate(data, random)
            assertTrue(q.size in 1..3)
            assertEquals(q.size, q.toSet().size)
        }
    }

    @Test
    fun `overrides are used about 90 percent of the time`() {
        val overrides = listOf("sfw", "frieren", "neko")
        val data = UserData(overrideTags = overrides, tagWeights = mapOf("learned_a" to 5.0, "learned_b" to 5.0))
        val random = Random(7)
        val runs = 5000
        val fromOverrides = (1..runs).count { FeedQueryGenerator.generate(data, random).all { it in overrides } }
        val ratio = fromOverrides.toDouble() / runs
        assertTrue("ratio was $ratio", ratio in 0.87..0.93)
    }

    @Test
    fun `overrides alone are always used`() {
        val data = UserData(overrideTags = listOf("a", "b"))
        val random = Random(3)
        repeat(200) { assertTrue(FeedQueryGenerator.generate(data, random).all { it in setOf("a", "b") }) }
    }

    @Test
    fun `heavier tags are picked more often`() {
        val pool = mapOf("heavy" to 90.0, "light" to 10.0)
        val random = Random(11)
        val heavy = (1..2000).count { FeedQueryGenerator.weightedSample(pool, 1, random) == listOf("heavy") }
        assertTrue(heavy in 1650..1950)
    }
}
