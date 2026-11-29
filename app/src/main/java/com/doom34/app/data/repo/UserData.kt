package com.doom34.app.data.repo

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
)

@Serializable
data class SearchEntry(
    val tags: List<String>,
    val timestamp: Long,
)
