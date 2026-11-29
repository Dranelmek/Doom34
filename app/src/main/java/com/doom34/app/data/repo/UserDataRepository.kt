package com.doom34.app.data.repo

import android.content.Context
import com.doom34.app.data.model.Post
import com.doom34.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the user-data JSON file (search history, learned tag weights, override tags, favorites).
 * All mutations go through [update]: it's serialized by a mutex and writes atomically (temp file + rename).
 */
@Singleton
class UserDataRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json,
    @ApplicationScope scope: CoroutineScope,
) {
    private val file = File(context.filesDir, FILE_NAME)
    private val mutex = Mutex()
    private val _data = MutableStateFlow(UserData())
    val data: StateFlow<UserData> = _data.asStateFlow()

    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch(Dispatchers.IO) {
            mutex.withLock {
                if (file.exists()) {
                    _data.value = runCatching { json.decodeFromString<UserData>(file.readText()) }
                        .getOrDefault(UserData())
                }
            }
            loaded.complete(Unit)
        }
    }

    /** The current data, after waiting for the file to load. Use it for one-off reads at startup, such as building the feed query. */
    suspend fun snapshot(): UserData {
        loaded.await()
        return _data.value
    }

    suspend fun recordSearch(tags: List<String>) {
        val clean = tags.map(String::trim).filter { it.isNotEmpty() && !it.startsWith("-") }
        if (clean.isEmpty()) return
        update { d ->
            d.copy(
                searchHistory = (listOf(SearchEntry(clean, System.currentTimeMillis())) + d.searchHistory)
                    .take(MAX_HISTORY),
                tagWeights = bump(d.tagWeights, clean, SEARCH_WEIGHT),
            )
        }
    }

    /** Called when a post is opened in scroll mode. Tags shared by many opened posts rise to the top. */
    suspend fun recordPostOpened(tags: List<String>) {
        val useful = tags.filter { it !in IGNORED_TAGS }
        if (useful.isEmpty()) return
        update { d -> d.copy(tagWeights = bump(d.tagWeights, useful, OPEN_WEIGHT)) }
    }

    suspend fun setOverrideTags(tags: List<String>) =
        update { it.copy(overrideTags = tags.map(String::trim).filter(String::isNotEmpty).distinct()) }

    suspend fun toggleFavorite(tag: String) = update { d ->
        val favs = if (tag in d.favoriteTags) d.favoriteTags - tag else d.favoriteTags + tag
        d.copy(favoriteTags = favs)
    }

    /** Adds the post to favorites (at the top), or removes it if it's already there. */
    suspend fun toggleFavoritePost(post: Post) = update { d ->
        val without = d.favoritePosts.filterNot { it.id == post.id }
        d.copy(favoritePosts = if (without.size == d.favoritePosts.size) listOf(post) + d.favoritePosts else without)
    }

    suspend fun toggleBlocked(tag: String) = update { d ->
        val t = TagFilter.normalize(tag)
        d.copy(blockedTags = if (t in d.blockedTags) d.blockedTags - t else d.blockedTags + t)
    }

    suspend fun setEthicalMode(on: Boolean) = update { it.copy(ethicalMode = on) }

    suspend fun setEthicalTags(tags: List<String>) =
        update { it.copy(ethicalTags = tags.map(TagFilter::normalize).filter(String::isNotEmpty).distinct()) }

    suspend fun toggleEthicalTag(tag: String) = update { d ->
        val t = TagFilter.normalize(tag)
        d.copy(ethicalTags = if (t in d.ethicalTags) d.ethicalTags - t else d.ethicalTags + t)
    }

    suspend fun resetEthicalTags() = update { it.copy(ethicalTags = UserData.DEFAULT_ETHICAL_TAGS) }

    suspend fun setBlockedTags(tags: List<String>) =
        update { it.copy(blockedTags = tags.map(TagFilter::normalize).filter(String::isNotEmpty).distinct()) }

    /** The whole user-data file as JSON, for Settings → Backup → Export. */
    suspend fun exportJson(): String = json.encodeToString(UserData.serializer(), snapshot())

    /** Merges a backup into the current data (see [UserDataMerge]) and returns what was added. */
    suspend fun importData(incoming: UserData): UserDataMerge.Summary {
        snapshot() // Make sure the file has loaded first, so the merge isn't based on empty data.
        lateinit var summary: UserDataMerge.Summary
        update { current ->
            val (merged, s) = UserDataMerge.merge(current, incoming)
            summary = s
            merged
        }
        return summary
    }

    suspend fun clearLearnedData() = update { it.copy(searchHistory = emptyList(), tagWeights = emptyMap()) }

    private suspend fun update(transform: (UserData) -> UserData) {
        mutex.withLock {
            val updated = transform(_data.value)
            _data.value = updated
            withContext(Dispatchers.IO) {
                val tmp = File(file.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json.encodeToString(UserData.serializer(), updated))
                if (!tmp.renameTo(file)) {
                    file.delete()
                    tmp.renameTo(file)
                }
            }
        }
    }

    /** Decays every weight, adds [amount] to [tags], and prunes, so the file stays small and the feed keeps changing. */
    private fun bump(weights: Map<String, Double>, tags: List<String>, amount: Double): Map<String, Double> {
        val next = HashMap<String, Double>(weights.size + tags.size)
        weights.forEach { (k, v) -> next[k] = v * DECAY }
        tags.forEach { next[it] = (next[it] ?: 0.0) + amount }
        return next.entries
            .filter { it.value >= MIN_WEIGHT }
            .sortedByDescending { it.value }
            .take(MAX_TAGS)
            .associate { it.key to it.value }
    }

    companion object {
        const val FILE_NAME = "doom34_data.json"
        const val MAX_HISTORY = 200
        const val MAX_TAGS = 500
        private const val SEARCH_WEIGHT = 3.0
        private const val OPEN_WEIGHT = 1.0
        private const val DECAY = 0.99
        private const val MIN_WEIGHT = 0.05

        /** Metadata tags that say nothing about content. Excluded from learning. */
        val IGNORED_TAGS = setOf(
            "highres", "absurdres", "tagme", "hi_res", "absurd_res", "artist_request",
            "source_request", "3d", "2d", "video", "animated", "sound", "webm", "mp4", "gif",
        )
    }
}
