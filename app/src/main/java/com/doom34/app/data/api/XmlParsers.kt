package com.doom34.app.data.api

import android.util.Xml
import com.doom34.app.data.model.Post
import com.doom34.app.data.model.Tag
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

/** Streaming parsers for the dapi XML responses. They're fast and allocate little. */
object XmlParsers {

    data class PostsXml(val totalCount: Int, val posts: List<Post>)

    fun parsePosts(input: InputStream): PostsXml {
        val parser = newParser(input)
        var count = 0
        val posts = ArrayList<Post>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "error", "response" -> parser.throwIfError()
                "posts" -> count = parser.attr("count").toIntOrNull() ?: 0
                "post" -> {
                    val id = parser.attr("id").toLongOrNull() ?: continue
                    posts += Post(
                        id = id,
                        previewUrl = parser.attr("preview_url"),
                        sampleUrl = parser.attr("sample_url"),
                        fileUrl = parser.attr("file_url"),
                        width = parser.attr("width").toIntOrNull() ?: 0,
                        height = parser.attr("height").toIntOrNull() ?: 0,
                        tags = parser.attr("tags").split(' ').filter { it.isNotBlank() }.map(HtmlEntities::decode),
                        score = parser.attr("score").toIntOrNull() ?: 0,
                        rating = parser.attr("rating"),
                    )
                }
            }
        }
        return PostsXml(count, posts)
    }

    fun parseTags(input: InputStream): List<Tag> {
        val parser = newParser(input)
        val tags = ArrayList<Tag>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == "error" || parser.name == "response") parser.throwIfError()
            if (parser.name == "tag") {
                val id = parser.attr("id").toLongOrNull() ?: continue
                tags += Tag(
                    id = id,
                    name = HtmlEntities.decode(parser.attr("name")),
                    count = parser.attr("count").toIntOrNull() ?: 0,
                    type = parser.attr("type").toIntOrNull() ?: 0,
                )
            }
        }
        return tags
    }

    private fun newParser(input: InputStream): XmlPullParser =
        Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(input, null)
        }

    private fun XmlPullParser.attr(name: String): String = getAttributeValue(null, name) ?: ""

    /**
     * Throws if the current element is an API error: `<error>text</error>`, or Gelbooru-style
     * `<response success="false" reason="…"/>`. A `<response>` that isn't a failure is ignored.
     */
    private fun XmlPullParser.throwIfError() {
        when (name) {
            "error" -> throw Rule34ApiException.fromErrorText(nextText())
            "response" -> if (attr("success").equals("false", ignoreCase = true)) {
                throw Rule34ApiException.fromErrorText(attr("reason").ifEmpty { attr("message") })
            }
        }
    }
}
