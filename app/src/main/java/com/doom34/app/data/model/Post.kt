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
    private val extension: String get() = fileUrl.substringAfterLast('.').substringBefore('?').lowercase()

    val isVideo: Boolean get() = extension in VIDEO_EXTENSIONS
    val isGif: Boolean get() = extension == "gif"

    /**
     * Best URL for on-screen viewing: the sample (smaller, loads faster) if the API gave one, otherwise the original.
     * GIFs always use the original, because their sample is a still frame.
     */
    val displayUrl: String get() = if (isGif) fileUrl else sampleUrl.ifBlank { fileUrl }

    /** Width / height, for `Modifier.aspectRatio`, so media is sized before it loads and nothing jumps. 1 if unknown. */
    val widthOverHeight: Float
        get() = if (width > 0 && height > 0) width.toFloat() / height else 1f

    private companion object {
        val VIDEO_EXTENSIONS = setOf("mp4", "webm")
    }
}
