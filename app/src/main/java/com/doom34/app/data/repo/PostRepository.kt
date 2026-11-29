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
) {
    /** [tags] is the raw space-separated query, exactly as typed on the website. [page] is 0-based. */
    suspend fun search(tags: String, page: Int): PageResult = withContext(Dispatchers.IO) {
        val parsed = api.posts(tags = tags.trim(), page = page).byteStream().use(XmlParsers::parsePosts)
        PageResult(
            posts = parsed.posts,
            totalCount = parsed.totalCount,
            page = page,
            pageSize = Rule34Api.PAGE_SIZE,
        )
    }
}
