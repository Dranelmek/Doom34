package com.doom34.app

import com.doom34.app.data.api.TagInfoParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TagInfoParserTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `type as name in a post list`() {
        val body = """[{"id":1,"tag_info":[{"tag":"frieren","count":9,"type":"character"},{"tag":"some_artist","count":3,"type":"artist"}]}]"""
        assertEquals(listOf("some_artist"), TagInfoParser.artistTags(body, json))
    }

    @Test
    fun `type as number, name key, single object`() {
        val body = """{"post":{"tag_info":[{"name":"a1","type":1},{"name":"g","type":0},{"name":"a2","type":"1"}]}}"""
        assertEquals(listOf("a1", "a2"), TagInfoParser.artistTags(body, json))
    }

    @Test
    fun `no artist gives empty list`() {
        assertEquals(emptyList<String>(), TagInfoParser.artistTags("""[{"tag_info":[{"tag":"x","type":"general"}]}]""", json))
    }

    @Test
    fun `missing tag_info or non-json gives null`() {
        assertNull(TagInfoParser.artistTags("""[{"id":1}]""", json))
        assertNull(TagInfoParser.artistTags("<error>Missing authentication</error>", json))
    }
}
