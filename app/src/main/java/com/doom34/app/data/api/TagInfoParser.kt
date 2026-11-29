package com.doom34.app.data.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Reads artist tags from the `fields=tag_info` JSON response. The format isn't documented, so this is lenient:
 * - it finds the first `tag_info` array anywhere in the response (a list of posts or a single object),
 * - the tag name can be under `tag` or `name`,
 * - the type can be a name (`"artist"`) or a booru type number (`1` = artist, also as the string `"1"`).
 * Pure (no Android), so it's unit-tested.
 */
object TagInfoParser {
    private const val ARTIST_TYPE_ID = 1

    /** Returns null if [body] isn't JSON or has no `tag_info`. */
    fun artistTags(body: String, json: Json): List<String>? {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return null
        val tagInfo = findTagInfo(root) ?: return null
        return tagInfo.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val name = (obj["tag"] ?: obj["name"])?.primitive()?.contentOrNull ?: return@mapNotNull null
            val type = obj["type"]?.primitive() ?: return@mapNotNull null
            val isArtist = type.contentOrNull.equals("artist", ignoreCase = true) ||
                (type.intOrNull ?: type.contentOrNull?.toIntOrNull()) == ARTIST_TYPE_ID
            name.takeIf { isArtist }
        }
    }

    private fun findTagInfo(element: JsonElement): JsonArray? = when (element) {
        is JsonObject -> (element["tag_info"] as? JsonArray) ?: element.values.firstNotNullOfOrNull(::findTagInfo)
        is JsonArray -> element.firstNotNullOfOrNull(::findTagInfo)
        else -> null
    }

    private fun JsonElement.primitive(): JsonPrimitive? = this as? JsonPrimitive
}
