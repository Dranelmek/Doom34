package com.doom34.app.data.api

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * rule34.xxx "dapi" (Gelbooru 0.2-style API). Docs: https://api.rule34.xxx/
 *
 * Posts and tags are requested as **XML** on purpose: the XML root `<posts count="N">`
 * carries the total match count (JSON doesn't), so one request gives both the page
 * contents and the pagination info. Parse with [XmlParsers].
 *
 * `api_key` / `user_id` are appended by [AuthInterceptor].
 */
interface Rule34Api {

    @GET("index.php?page=dapi&s=post&q=index")
    suspend fun posts(
        @Query("tags") tags: String,
        @Query("pid") page: Int,
        @Query("limit") limit: Int = PAGE_SIZE,
    ): ResponseBody

    /** One post as JSON with `tag_info` (each tag's type), used to find the artist. The format isn't documented: see TagRepository.artistTags. */
    @GET("index.php?page=dapi&s=post&q=index&json=1&fields=tag_info")
    suspend fun postWithTagInfo(@Query("id") id: Long): ResponseBody

    @GET("index.php?page=dapi&s=tag&q=index")
    suspend fun tags(
        @Query("pid") page: Int,
        @Query("limit") limit: Int = 100,
    ): ResponseBody

    /** Unofficial autocomplete. Returns a JSON array of `{label, value}`. */
    @GET("autocomplete.php")
    suspend fun autocomplete(@Query("q") query: String): ResponseBody

    companion object {
        const val BASE_URL = "https://api.rule34.xxx/"

        /** Matches the website's page size. Hard API max is 1000. */
        const val PAGE_SIZE = 42
    }
}
