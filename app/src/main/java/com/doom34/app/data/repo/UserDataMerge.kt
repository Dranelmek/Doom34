package com.doom34.app.data.repo

/**
 * Merges an imported backup into the current user data. Nothing existing is removed or overwritten:
 * - favorite posts: imported ones not already saved are added after the existing ones (matched by post id);
 * - favorite, override and blocked tags: union;
 * - search history: combined, newest first, deduplicated, capped;
 * - learned tag weights: per tag, the higher weight wins, then pruned to the usual cap.
 * Pure, so it's unit-tested.
 */
object UserDataMerge {

    data class Summary(
        val favoritePosts: Int,
        val favoriteTags: Int,
        val blockedTags: Int,
        val overrideTags: Int,
        val learnedTags: Int,
    ) {
        val isEmpty: Boolean get() = favoritePosts + favoriteTags + blockedTags + overrideTags + learnedTags == 0

        fun describe(): String = if (isEmpty) "Nothing new to import." else listOf(
            favoritePosts to "favorite post",
            favoriteTags to "favorite tag",
            blockedTags to "blocked tag",
            overrideTags to "override tag",
            learnedTags to "learned feed tag",
        ).filter { it.first > 0 }.joinToString(", ", prefix = "Imported ") { (n, what) -> "$n $what${if (n == 1) "" else "s"}" }
    }

    fun merge(current: UserData, incoming: UserData): Pair<UserData, Summary> {
        val knownPosts = current.favoritePosts.mapTo(HashSet()) { it.id }
        val newPosts = incoming.favoritePosts.filter { it.id !in knownPosts }.distinctBy { it.id }

        fun unionNew(a: List<String>, b: List<String>) = b.filter { it !in a.toSet() }.distinct()
        val newFavTags = unionNew(current.favoriteTags, incoming.favoriteTags)
        val newBlocked = unionNew(current.blockedTags, incoming.blockedTags)
        val newOverrides = unionNew(current.overrideTags, incoming.overrideTags)
        // The ethical gooning list is merged too. Its on/off switch is a setting, so the current one is kept.
        val newEthical = unionNew(current.ethicalTags, incoming.ethicalTags)

        val weights = HashMap(current.tagWeights)
        incoming.tagWeights.forEach { (tag, w) -> weights[tag] = maxOf(weights[tag] ?: 0.0, w) }
        val mergedWeights = weights.entries
            .sortedByDescending { it.value }
            .take(UserDataRepository.MAX_TAGS)
            .associate { it.key to it.value }
        val newLearned = mergedWeights.keys.count { it !in current.tagWeights }

        val history = (current.searchHistory + incoming.searchHistory)
            .distinctBy { it.timestamp to it.tags }
            .sortedByDescending { it.timestamp }
            .take(UserDataRepository.MAX_HISTORY)

        val merged = current.copy(
            favoritePosts = current.favoritePosts + newPosts,
            favoriteTags = current.favoriteTags + newFavTags,
            blockedTags = current.blockedTags + newBlocked,
            overrideTags = current.overrideTags + newOverrides,
            ethicalTags = current.ethicalTags + newEthical,
            tagWeights = mergedWeights,
            searchHistory = history,
        )
        return merged to Summary(newPosts.size, newFavTags.size, newBlocked.size, newOverrides.size, newLearned)
    }
}
