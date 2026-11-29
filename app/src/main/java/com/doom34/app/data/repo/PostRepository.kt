package com.doom34.app.data.repo

import com.doom34.app.data.api.Rule34Api
import com.doom34.app.data.api.XmlParsers
import com.doom34.app.data.model.PageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PostRepository @Inject constructor(
    private val api: Rule34Api,
    private val userData: UserDataRepository,
) {
    /**
     * [tags] is the raw space-separated query, exactly as typed on the website. [page] is 0-based.
     * Blocked tags are applied here, so every tab and scroll mode respects them (see [TagFilter]).
     * Callers keep using their original query, and exclusions are added fresh on every request.
     */
    suspend fun search(tags: String, page: Int): PageResult = withContext(Dispatchers.IO) {
        val blocked = userData.snapshot().excludedTags // Blocked tags plus the ethical list while it's on.
        val query = TagFilter.applyToQuery(tags, blocked)
        val parsed = api.posts(tags = query, page = page).byteStream().use(XmlParsers::parsePosts)
        PageResult(
            posts = TagFilter.filterPosts(parsed.posts, blocked.toSet()),
            totalCount = parsed.totalCount,
            page = page,
            pageSize = Rule34Api.PAGE_SIZE,
        )
    }
}
