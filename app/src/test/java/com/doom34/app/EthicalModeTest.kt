package com.doom34.app

import com.doom34.app.data.feed.FeedQueryGenerator
import com.doom34.app.data.repo.TagFilter
import com.doom34.app.data.repo.UserData
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EthicalModeTest {

    @Test
    fun `ethical list only applies while ethical mode is on`() {
        val off = UserData(blockedTags = listOf("spiders"), ethicalTags = listOf("ai_generated"))
        assertEquals(listOf("spiders"), off.excludedTags)
        val on = off.copy(ethicalMode = true)
        assertEquals(listOf("ai_generated", "spiders"), on.excludedTags)
    }

    @Test
    fun `excluded tags are deduplicated across both lists`() {
        val d = UserData(ethicalMode = true, blockedTags = listOf("gore"), ethicalTags = listOf("gore", "loli"))
        assertEquals(listOf("gore", "loli"), d.excludedTags)
    }

    @Test
    fun `ethical tags go into the query exclusions while on`() {
        val d = UserData(ethicalMode = true, ethicalTags = listOf("ai_generated"))
        assertEquals("frieren -ai_generated", TagFilter.applyToQuery("frieren", d.excludedTags))
    }

    @Test
    fun `feed never picks ethical-listed tags while on, but may when off`() {
        val data = UserData(tagWeights = mapOf("ai_generated" to 100.0, "frieren" to 1.0), ethicalTags = listOf("ai_generated"))
        val random = Random(1)
        val on = data.copy(ethicalMode = true)
        repeat(500) { assertTrue("ai_generated" !in FeedQueryGenerator.generate(on, random)) }
        assertTrue((1..200).any { "ai_generated" in FeedQueryGenerator.generate(data, random) })
    }

    @Test
    fun `older data files get the default ethical list, switched off`() {
        val old = Json { ignoreUnknownKeys = true }.decodeFromString(UserData.serializer(), """{"version":1,"blockedTags":["x"]}""")
        assertEquals(false, old.ethicalMode)
        assertEquals(UserData.DEFAULT_ETHICAL_TAGS, old.ethicalTags)
        assertEquals(listOf("x"), old.excludedTags)
    }
}
