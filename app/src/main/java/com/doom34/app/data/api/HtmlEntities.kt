package com.doom34.app.data.api

/**
 * The site stores tag names HTML-escaped and sends them that way, for example `frieren_beyond_journey&#039;s_end`.
 * It also escapes whatever is typed into a search. So the name to show and to search with is the stored name decoded
 * **exactly once**: searching `frieren_beyond_journey's_end` is escaped by the site back to the stored name.
 *
 * Decoding only once matters. Junk tags that were escaped twice (`…&amp;#039;s_end`) then keep their own distinct name
 * (`…&#039;s_end`), instead of turning into the real tag's name and finding the wrong posts. This is pure Kotlin, not
 * android.text.Html, so it's unit-testable on the JVM.
 */
object HtmlEntities {
    private val ENTITY = Regex("""&(#\d+|#[xX][0-9a-fA-F]+|amp|quot|apos|lt|gt);""")

    fun decode(text: String): String {
        if ('&' !in text) return text
        return ENTITY.replace(text) { m -> decodeOne(m.groupValues[1]) ?: m.value }
    }

    private fun decodeOne(name: String): String? = when {
        name.startsWith("#x") || name.startsWith("#X") -> name.drop(2).toIntOrNull(16)?.let(::codePoint)
        name.startsWith("#") -> name.drop(1).toIntOrNull()?.let(::codePoint)
        name == "amp" -> "&"
        name == "quot" -> "\""
        name == "apos" -> "'"
        name == "lt" -> "<"
        name == "gt" -> ">"
        else -> null
    }

    private fun codePoint(cp: Int): String? = if (Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else null
}
