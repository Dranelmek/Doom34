package com.doom34.app.data.model

import com.doom34.app.data.api.HtmlEntities

/** One autocomplete suggestion: the tag, and its post count if the site gave one. */
data class TagSuggestion(val tag: String, val count: Int?) {
    companion object {
        private val COUNT = Regex("""\((\d+)\)\s*$""")

        /** The autocomplete endpoint returns `{label: "frieren (12345)", value: "frieren"}`, sometimes HTML-escaped. */
        fun from(value: String, label: String): TagSuggestion =
            TagSuggestion(tag = HtmlEntities.decode(value), count = COUNT.find(label)?.groupValues?.get(1)?.toIntOrNull())
    }
}

/**
 * Editing a space-separated tag query while typing. Suggestions are for the last term, the one being typed.
 * A leading `-` (exclusion) is kept, so "frieren -gor" suggests for "gor" and picking "gore" gives "frieren -gore ".
 */
object TagInput {
    /** The term being typed without its `-`, or "" if the input ends with a space (a new term hasn't started). */
    fun lastTerm(input: String): String =
        if (input.isEmpty() || input.last().isWhitespace()) "" else input.substringAfterLast(' ').removePrefix("-")

    /** Replaces the term being typed with [tag], keeping a leading `-`, and adds a space for the next tag. */
    fun replaceLastTerm(input: String, tag: String): String {
        val head = input.substringBeforeLast(' ', missingDelimiterValue = "")
        val last = input.substringAfterLast(' ')
        val prefix = if (last.startsWith("-")) "-" else ""
        return listOf(head, "$prefix$tag").filter { it.isNotEmpty() }.joinToString(" ") + " "
    }
}
