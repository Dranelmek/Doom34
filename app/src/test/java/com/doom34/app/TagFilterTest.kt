package com.doom34.app

import com.doom34.app.data.feed.FeedQueryGenerator
import com.doom34.app.data.model.Post
import com.doom34.app.data.repo.TagFilter
import com.doom34.app.data.repo.UserData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TagFilterTest {

    private fun post(id: Long, vararg tags: String) = Post(
        id = id, previewUrl = "", sampleUrl = "", fileUrl = "", width = 1, height = 1,
        tags = tags.toList(), score = 0, rating = "",
    )

    @Test
    fun `blocked tags are appended as exclusions`() {
        assertEquals("frieren -gore -spiders", TagFilter.applyToQuery(" frieren ", listOf("gore", "spiders")))
    }

    @Test
    fun `existing exclusions are not duplicated`() {
        assertEquals("frieren -gore", TagFilter.applyToQuery("frieren -gore", listOf("gore")))
    }

    @Test
    fun `query exclusions are capped`() {
        val blocked = (1..40).map { "t$it" }
        val q = TagFilter.applyToQuery("x", blocked)
        assertEquals(TagFilter.MAX_QUERY_EXCLUSIONS, q.split(' ').count { it.startsWith("-") })
    }

    @Test
    fun `posts with blocked tags are dropped`() {
        val posts = listOf(post(1, "a", "b"), post(2, "a", "gore"), post(3, "c"))
        assertEquals(listOf(1L, 3L), TagFilter.filterPosts(posts, setOf("gore")).map { it.id })
    }

    @Test
    fun `normalize matches rule34 tag format`() {
        assertEquals("long_tag_name", TagFilter.normalize("  Long Tag  Name "))
    }

    @Test
    fun `feed never picks blocked tags`() {
        val data = UserData(
            overrideTags = listOf("ok", "bad"),
            tagWeights = mapOf("good" to 5.0, "bad" to 50.0),
            blockedTags = listOf("bad"),
        )
        val random = Random(5)
        repeat(1000) { assertTrue("bad" !in FeedQueryGenerator.generate(data, random)) }
    }
}
