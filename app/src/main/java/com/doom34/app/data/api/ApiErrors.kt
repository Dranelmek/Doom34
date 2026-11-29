package com.doom34.app.data.api

/**
 * The API answered, but with an error instead of results. This happens, for example, with `<error>Missing authentication…</error>`
 * when no or wrong credentials are sent, or `<response success="false" reason="…"/>` when the search breaks.
 */
sealed class Rule34ApiException(message: String) : Exception(message) {
    /** No credentials were sent, or they were rejected. */
    class Authentication(message: String) : Rule34ApiException(message)

    /** Any other error the API reported. */
    class Api(message: String) : Rule34ApiException(message)

    companion object {
        private val AUTH_HINTS = listOf("authentication", "api_key", "api key", "user_id", "unauthorized")

        fun fromErrorText(text: String): Rule34ApiException {
            val clean = text.trim().ifEmpty { "Unknown API error" }
            return if (AUTH_HINTS.any { clean.contains(it, ignoreCase = true) }) Authentication(clean) else Api(clean)
        }
    }
}

/**
 * Works out user_id and api_key from what the user typed or pasted into the two Settings fields.
 * Either field may hold the credentials line from the site's Options page (`&api_key=abc123&user_id=42`),
 * also HTML-escaped (`&amp;`), URL-encoded (`%26`, `%3D`), with `:` instead of `=`, or with quotes and spaces.
 * Otherwise each field is taken as a plain value.
 */
object CredentialParser {
    private val API_KEY = Regex("""api_key\s*[=:]\s*["']?([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
    private val USER_ID = Regex("""user_id\s*[=:]\s*["']?(\d+)""", RegexOption.IGNORE_CASE)
    private val PLAIN_KEY = Regex("""[A-Za-z0-9_-]+""")

    /** A null value means none was found. */
    data class Parsed(val userId: String?, val apiKey: String?)

    fun resolve(userIdField: String, apiKeyField: String): Parsed {
        val a = normalize(userIdField)
        val b = normalize(apiKeyField)
        val apiKey = find(API_KEY, a) ?: find(API_KEY, b)
            ?: b.trim().takeIf { PLAIN_KEY.matches(it) && !it.all(Char::isDigit) }
        val userId = find(USER_ID, a) ?: find(USER_ID, b)
            ?: a.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        return Parsed(userId = userId, apiKey = apiKey)
    }

    private fun find(regex: Regex, text: String) = regex.find(text)?.groupValues?.get(1)

    private fun normalize(text: String) = text
        .replace("&amp;", "&", ignoreCase = true)
        .replace("%26", "&")
        .replace("%3D", "=", ignoreCase = true)
}
