package com.doom34.app.data.repo

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.doom34.app.BuildConfig
import com.doom34.app.data.model.Post
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Saving and sharing post media: copying an image to the clipboard, and downloading the original file. */
@Singleton
class MediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
) {
    /**
     * Downloads the image (the sample, or the original GIF) into the cache and puts it on the clipboard as a content URI,
     * so it can be pasted into other apps. Only the latest copied file is kept.
     */
    suspend fun copyImageToClipboard(post: Post) {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, post.fileName)
            client.newCall(Request.Builder().url(post.displayUrl).build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("Empty response")
                file.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            FileProvider.getUriForFile(context, AUTHORITY, file)
        }
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "Doom34 image", uri))
    }

    /** Downloads the original file to Pictures/Doom34 with the system download manager, which shows a notification. */
    fun download(post: Post) {
        val request = DownloadManager.Request(Uri.parse(post.fileUrl))
            .setTitle(post.fileName)
            .setDescription("Doom34")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Doom34/${post.fileName}")
        context.getSystemService(DownloadManager::class.java).enqueue(request)
    }

    companion object {
        /** Must match the provider in AndroidManifest.xml and the path in res/xml/file_paths.xml. */
        const val AUTHORITY = "${BuildConfig.APPLICATION_ID}.fileprovider"
        private const val SHARED_DIR = "shared"
    }
}
