package com.doom34.app.data.model

/** One page of posts plus the total match count, used to work out the page count. */
data class PageResult(
    val posts: List<Post>,
    val totalCount: Int,
    /** 0-based page index (the API's `pid`). The UI shows `page + 1`. */
    val page: Int,
    val pageSize: Int,
) {
    val totalPages: Int get() = if (totalCount <= 0) 0 else (totalCount + pageSize - 1) / pageSize
    val hasPrevious: Boolean get() = page > 0
    val hasNext: Boolean get() = page + 1 < totalPages
}
