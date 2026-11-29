package com.doom34.app.data.feed

import com.doom34.app.data.repo.UserData
import kotlin.random.Random

/**
 * Builds the Feed tab's search query. It's kept simple on purpose, because rule34 search
 * is an AND over tags and more than about 3 tags usually returns nothing.
 *
 * 1. If the user set override tags, use them [OVERRIDE_CHANCE] of the time.
 * 2. Otherwise sample from learned tag weights (searches and opened posts), weighted, without replacement.
 * 3. A query has 1–3 tags (1 and 2 are more likely than 3).
 * 4. With no data at all, return "" (latest posts).
 * Blocked tags are never picked.
 *
 * This is a pure function of its inputs, so it can be unit-tested with a seeded [Random].
 */
object FeedQueryGenerator {

    const val OVERRIDE_CHANCE = 0.9

    fun generate(data: UserData, random: Random = Random.Default): List<String> {
        val blocked = data.excludedTags.toSet()
        val overrides = data.overrideTags.filter { it !in blocked }
        val learned = data.tagWeights.filter { (tag, weight) -> weight > 0.0 && tag !in blocked }

        val useOverrides = overrides.isNotEmpty() &&
            (learned.isEmpty() || random.nextDouble() < OVERRIDE_CHANCE)

        val pool: Map<String, Double> = when {
            useOverrides -> overrides.associateWith { 1.0 }
            learned.isNotEmpty() -> learned
            else -> return emptyList()
        }
        return weightedSample(pool, pickTagCount(random).coerceAtMost(pool.size), random)
    }

    /** 1 tag 45%, 2 tags 40%, 3 tags 15%. */
    internal fun pickTagCount(random: Random): Int {
        val r = random.nextDouble()
        return when {
            r < 0.45 -> 1
            r < 0.85 -> 2
            else -> 3
        }
    }

    internal fun weightedSample(pool: Map<String, Double>, n: Int, random: Random): List<String> {
        val remaining = pool.toMutableMap()
        val picked = ArrayList<String>(n)
        repeat(n) {
            val total = remaining.values.sum()
            if (total <= 0.0) return picked
            var target = random.nextDouble() * total
            var choice = remaining.keys.last()
            for ((tag, weight) in remaining) {
                target -= weight
                if (target < 0) {
                    choice = tag
                    break
                }
            }
            picked += choice
            remaining.remove(choice)
        }
        return picked
    }
}
