package com.doom34.app.data.repo

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Original image files for the tiled tall-image viewer (TallImage), which needs a local file to decode strips from with
 * BitmapRegionDecoder. Coil's cache can't be used for this, because it stores the downscaled bitmap rather than a file
 * we can read regions of. Keeps the most recent [MAX_FILES] files in cacheDir/large_images.
 */
@Singleton
class LargeImageCache @Inject constructor(
    @ApplicationContext context: Context,
    private val client: OkHttpClient,
) {
    private val dir = File(context.cacheDir, "large_images")
    private val locks = ConcurrentHashMap<String, Mutex>()

    /** The downloaded file for [url], fetching it first if needed. The same URL is never downloaded twice at once. */
    suspend fun get(url: String): File = withContext(Dispatchers.IO) {
        val file = File(dir, sha1(url))
        locks.getOrPut(url) { Mutex() }.withLock {
            if (!file.exists()) {
                dir.mkdirs()
                val tmp = File(dir, "${file.name}.part")
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    val body = response.body ?: throw IOException("Empty response")
                    tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (!tmp.renameTo(file)) throw IOException("Couldn't save image")
                trim()
            }
            file.setLastModified(System.currentTimeMillis())
        }
        file
    }

    private fun trim() {
        val files = dir.listFiles { f -> !f.name.endsWith(".part") } ?: return
        files.sortedByDescending { it.lastModified() }.drop(MAX_FILES).forEach { it.delete() }
    }

    private fun sha1(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MAX_FILES = 30
    }
}
