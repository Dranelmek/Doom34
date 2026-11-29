package com.doom34.app.data.repo

import com.doom34.app.data.api.Rule34Api
import com.doom34.app.data.api.TagInfoParser
import com.doom34.app.data.api.XmlParsers
import com.doom34.app.data.model.Post
import com.doom34.app.data.model.TagSuggestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class TagRepository @Inject constructor(
    private val api: Rule34Api,
    private val json: Json,
) {
    @Serializable
    private data class AutocompleteItem(val label: String = "", val value: String = "")

    /** Tag suggestions for [prefix], most popular first, as the site orders them. Empty on any failure. */
    suspend fun autocomplete(prefix: String): List<TagSuggestion> = withContext(Dispatchers.IO) {
        if (prefix.isBlank()) return@withContext emptyList()
        val body = try {
            api.autocomplete(prefix.trim()).use { it.string() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext emptyList()
        }
        runCatching {
            json.decodeFromString<List<AutocompleteItem>>(body)
                .filter { it.value.isNotBlank() }
                .map { TagSuggestion.from(it.value, it.label) }
        }.getOrDefault(emptyList())
    }

    /**
     * The artist tag(s) of [post]. Returns an empty list if none are tagged, and null if the types couldn't be
     * fetched or understood (the UI then lets the user pick from the tag list).
     */
    suspend fun artistTags(post: Post): List<String>? = withContext(Dispatchers.IO) {
        val body = try {
            api.postWithTagInfo(post.id).use { it.string() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext null
        }
        TagInfoParser.artistTags(body, json)
    }

    /**
     * A random existing tag with enough posts to fill a page.
     * Strategy: pick a random page of the tag list and keep tags with a count of at least [MIN_POSTS].
     * If several tries find nothing, fall back to a random tag from a random recent post.
     * TODO: tune [TAG_PAGES] once the real tag-list size and default ordering are confirmed.
     */
    suspend fun randomTag(random: Random = Random.Default): String? = withContext(Dispatchers.IO) {
        repeat(MAX_TRIES) {
            val tags = api.tags(page = random.nextInt(TAG_PAGES)).byteStream().use(XmlParsers::parseTags)
            tags.filter { it.count >= MIN_POSTS }.randomOrNull(random)?.let { return@withContext it.name }
        }
        val posts = api.posts(tags = "", page = random.nextInt(200)).byteStream().use(XmlParsers::parsePosts)
        posts.posts.randomOrNull(random)?.tags?.randomOrNull(random)
    }

    private companion object {
        const val MIN_POSTS = 50
        const val TAG_PAGES = 2000
        const val MAX_TRIES = 4
    }
}
