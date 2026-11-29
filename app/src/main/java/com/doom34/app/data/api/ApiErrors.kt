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

/** Parses the credentials line from the site's Options page, e.g. `&api_key=abc123&user_id=42`. */
object CredentialParser {
    private val API_KEY = Regex("""api_key=([^&\s]+)""")
    private val USER_ID = Regex("""user_id=([^&\s]+)""")

    data class Credentials(val userId: String, val apiKey: String)

    /** Returns null if [text] doesn't contain both `api_key=` and `user_id=`. */
    fun parse(text: String): Credentials? {
        val key = API_KEY.find(text)?.groupValues?.get(1) ?: return null
        val id = USER_ID.find(text)?.groupValues?.get(1) ?: return null
        return Credentials(userId = id, apiKey = key)
    }
}
