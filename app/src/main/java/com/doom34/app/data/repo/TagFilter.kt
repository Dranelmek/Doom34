package com.doom34.app.data.repo

import com.doom34.app.data.model.Post

/**
 * Applies the user's blocked tags (Settings → Blocked tags). It's pure so it can be unit-tested. PostRepository uses it on every search.
 *
 * Two layers:
 * 1. Server side: up to [MAX_QUERY_EXCLUSIONS] blocked tags are added to the query as `-tag`, so pages stay (nearly) full.
 *    It's capped because the API's limit on tags per query isn't documented, and a query that's too long could fail the whole search.
 * 2. Client side: any post that still has a blocked tag is dropped. This always covers every blocked tag.
 */
object TagFilter {
    const val MAX_QUERY_EXCLUSIONS = 15

    /** Lowercases, trims, and joins words with underscores, matching rule34's tag format. */
    fun normalize(tag: String): String = tag.trim().lowercase().replace(Regex("""\s+"""), "_")

    fun applyToQuery(query: String, blocked: Collection<String>): String {
        if (blocked.isEmpty()) return query.trim()
        val terms = query.trim().split(' ').filter { it.isNotBlank() }
        val alreadyExcluded = terms.filter { it.startsWith("-") }.map { it.removePrefix("-") }.toSet()
        val exclusions = blocked.asSequence()
            .filter { it !in alreadyExcluded }
            .take(MAX_QUERY_EXCLUSIONS)
            .map { "-$it" }
        return (terms + exclusions).joinToString(" ")
    }

    fun filterPosts(posts: List<Post>, blocked: Set<String>): List<Post> =
        if (blocked.isEmpty()) posts else posts.filter { post -> post.tags.none { it in blocked } }
}
