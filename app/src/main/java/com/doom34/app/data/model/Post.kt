package com.doom34.app.data.model

/** A single post as returned by the dapi post endpoint (XML attributes). */
data class Post(
    val id: Long,
    val previewUrl: String,
    val sampleUrl: String,
    val fileUrl: String,
    val width: Int,
    val height: Int,
    val tags: List<String>,
    val score: Int,
    val rating: String,
) {
    /** Best URL for on-screen viewing: the sample if the API gave one, otherwise the original. */
    val displayUrl: String get() = sampleUrl.ifBlank { fileUrl }

    val isVideo: Boolean
        get() = fileUrl.substringAfterLast('.').lowercase() in VIDEO_EXTENSIONS

    /** Height / width, used to size items before the image loads (avoids layout jumps). */
    val aspectRatio: Float
        get() = if (width > 0 && height > 0) height.toFloat() / width else 1f

    private companion object {
        val VIDEO_EXTENSIONS = setOf("mp4", "webm")
    }
}
