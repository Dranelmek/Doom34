package com.doom34.app

import com.doom34.app.data.model.Post
import com.doom34.app.data.repo.SearchEntry
import com.doom34.app.data.repo.UserData
import com.doom34.app.data.repo.UserDataMerge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDataMergeTest {

    private fun post(id: Long) = Post(id, "", "", "", 1, 1, listOf("t"), 0, "")

    @Test
    fun `imports into empty data`() {
        val backup = UserData(
            favoritePosts = listOf(post(1), post(2), post(3)),
            favoriteTags = listOf("a", "b"),
            tagWeights = mapOf("x" to 2.0),
            searchHistory = listOf(SearchEntry(listOf("q"), 10)),
        )
        val (merged, summary) = UserDataMerge.merge(UserData(), backup)
        assertEquals(listOf(1L, 2L, 3L), merged.favoritePosts.map { it.id })
        assertEquals(listOf("a", "b"), merged.favoriteTags)
        assertEquals(1, merged.searchHistory.size)
        assertEquals("Imported 3 favorite posts, 2 favorite tags, 1 learned feed tag", summary.describe())
    }

    @Test
    fun `never removes or duplicates existing data`() {
        val current = UserData(
            favoritePosts = listOf(post(2), post(9)),
            favoriteTags = listOf("b", "c"),
            blockedTags = listOf("gore"),
            tagWeights = mapOf("x" to 5.0, "y" to 1.0),
        )
        val backup = UserData(
            favoritePosts = listOf(post(1), post(2)),
            favoriteTags = listOf("a", "b"),
            tagWeights = mapOf("x" to 2.0, "y" to 3.0),
        )
        val (merged, summary) = UserDataMerge.merge(current, backup)
        assertEquals(listOf(2L, 9L, 1L), merged.favoritePosts.map { it.id })
        assertEquals(listOf("b", "c", "a"), merged.favoriteTags)
        assertEquals(listOf("gore"), merged.blockedTags)
        assertEquals(5.0, merged.tagWeights["x"]!!, 0.0) // the higher weight wins
        assertEquals(3.0, merged.tagWeights["y"]!!, 0.0)
        assertEquals(1, summary.favoritePosts)
        assertEquals(1, summary.favoriteTags)
    }

    @Test
    fun `importing the same backup twice adds nothing the second time`() {
        val backup = UserData(favoritePosts = listOf(post(1)), favoriteTags = listOf("a"))
        val (once, _) = UserDataMerge.merge(UserData(), backup)
        val (twice, summary) = UserDataMerge.merge(once, backup)
        assertEquals(once, twice)
        assertTrue(summary.isEmpty)
        assertEquals("Nothing new to import.", summary.describe())
    }
}
