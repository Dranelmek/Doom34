package com.doom34.app.data.repo

import com.doom34.app.data.model.Post
import kotlinx.serialization.Serializable

/**
 * Contents of `filesDir/doom34_data.json`. Bump [version] and migrate in
 * [UserDataRepository] if you make a breaking change.
 */
@Serializable
data class UserData(
    val version: Int = 1,
    /** Most recent first. Capped at [UserDataRepository.MAX_HISTORY]. */
    val searchHistory: List<SearchEntry> = emptyList(),
    /** Learned interest per tag, from searches and opened posts. Decays over time. */
    val tagWeights: Map<String, Double> = emptyMap(),
    /** Settings → Feed. When non-empty, the feed uses these 90% of the time. */
    val overrideTags: List<String> = emptyList(),
    /** Random tab ☆ favorites. */
    val favoriteTags: List<String> = emptyList(),
    /** Settings → Blocked tags. Posts with these never show, and Feed and Random never pick them. */
    val blockedTags: List<String> = emptyList(),
    /** Posts saved with "Favorite" in the long-press menu, most recent first. Shown in Feed → Favorites. */
    val favoritePosts: List<Post> = emptyList(),
    /** Settings → Ethical gooning. While on, [ethicalTags] are hidden too, as if they were blocked. */
    val ethicalMode: Boolean = false,
    /**
     * The ethical gooning list. It's separate from [blockedTags] and only applies while [ethicalMode] is on. It starts with
     * [DEFAULT_ETHICAL_TAGS] (also for older data files that don't have the field yet) and can be edited in Settings.
     */
    val ethicalTags: List<String> = DEFAULT_ETHICAL_TAGS,
) {
    /**
     * Every tag to hide right now: the ethical list (while ethical mode is on) followed by the blocked tags. Use this,
     * not [blockedTags], wherever posts or tags are filtered. It's computed, not stored.
     */
    val excludedTags: List<String>
        get() = if (ethicalMode) (ethicalTags + blockedTags).distinct() else blockedTags

    companion object {
        /**
         * Starting ethical gooning list: AI-generated art, and subjects involving minors, non-consent, violence or animals.
         * Rough order of how common they are on the site, because only the first few are excluded inside the search
         * query itself (TagFilter.MAX_QUERY_EXCLUSIONS) and the rest are filtered out of the results afterwards.
         */
        val DEFAULT_ETHICAL_TAGS = listOf(
            "ai_generated", "loli", "shota", "ai_assisted", "rape", "gore", "stable_diffusion",
            "non-consensual", "guro", "young", "cub", "bestiality", "zoophilia", "novelai",
            "toddlercon", "necrophilia", "snuff", "midjourney", "nai_diffusion",
        )
    }
}

@Serializable
data class SearchEntry(
    val tags: List<String>,
    val timestamp: Long,
)
