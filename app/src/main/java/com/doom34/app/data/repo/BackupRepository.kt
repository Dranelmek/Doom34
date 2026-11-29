package com.doom34.app.data.repo

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings → Backup: writes the user data to, or reads it from, a file the user picks with the system file picker
 * (Storage Access Framework, so no storage permission is needed). The API key and app settings aren't included.
 */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userData: UserDataRepository,
    private val json: Json,
) {
    class InvalidBackupException(message: String) : Exception(message)

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val text = userData.exportJson()
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Can't write to that file")
        out.use { it.write(text.toByteArray()) }
    }

    suspend fun import(uri: Uri): UserDataMerge.Summary = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Can't open that file")
        val text = input.use { it.readBytes().decodeToString() }
        val incoming = try {
            json.decodeFromString(UserData.serializer(), text)
        } catch (e: SerializationException) {
            throw InvalidBackupException("That file isn't a Doom34 backup.")
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("That file isn't a Doom34 backup.")
        }
        userData.importData(incoming)
    }
}
