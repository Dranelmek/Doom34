package com.doom34.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialParser
import android.net.Uri
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.data.repo.BackupRepository
import com.doom34.app.data.repo.SettingsRepository
import com.doom34.app.data.repo.UserData
import com.doom34.app.data.repo.UserDataRepository
import com.doom34.app.lock.AppLockManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val userDataRepo: UserDataRepository,
    private val appLock: AppLockManager,
    private val backup: BackupRepository,
) : ViewModel() {

    /** Result of the last export or import, shown in Settings → Backup. */
    private val _backupMessage = MutableStateFlow<StatusMessage?>(null)
    val backupMessage: StateFlow<StatusMessage?> = _backupMessage.asStateFlow()

    fun exportTo(uri: Uri) = launch {
        _backupMessage.value = try {
            backup.export(uri)
            StatusMessage("Exported.", isError = false)
        } catch (e: Exception) {
            StatusMessage("Export failed: ${e.message ?: "error"}", isError = true)
        }
    }

    fun importFrom(uri: Uri) = launch {
        _backupMessage.value = try {
            StatusMessage(backup.import(uri).describe(), isError = false)
        } catch (e: Exception) {
            StatusMessage(e.message ?: "Import failed", isError = true)
        }
    }

    val settings: Flow<AppSettings> = settingsRepo.settings
    val userData: StateFlow<UserData> = userDataRepo.data

    /** Result of the last credentials save, shown under the Save button. */
    private val _credentialsMessage = MutableStateFlow<StatusMessage?>(null)
    val credentialsMessage: StateFlow<StatusMessage?> = _credentialsMessage.asStateFlow()

    data class StatusMessage(val text: String, val isError: Boolean)

    fun setDarkMode(value: Boolean) = launch { settingsRepo.setDarkMode(value) }
    fun setGridColumns(value: Int) = launch { settingsRepo.setGridColumns(value) }
    fun setInfiniteScroll(value: Boolean) = launch { settingsRepo.setInfiniteScroll(value) }
    fun setShowTagsInScroll(value: Boolean) = launch { settingsRepo.setShowTagsInScroll(value) }

    /** The caller checks DeviceAuth.isAvailable first. Turning it on doesn't lock right away, because the user is here. */
    fun setAppLock(value: Boolean) = launch {
        if (value) appLock.unlock()
        settingsRepo.setAppLock(value)
    }

    /**
     * Accepts plain values or the whole `&api_key=…&user_id=…` line pasted into either field.
     * Saves whatever it found and keeps the stored value for anything it didn't find, then reports exactly what happened.
     */
    fun saveCredentials(userIdField: String, apiKeyField: String) = launch {
        val parsed = CredentialParser.resolve(userIdField, apiKeyField)
        val current = settingsRepo.settings.first()
        if (parsed.userId == null && parsed.apiKey == null) {
            _credentialsMessage.value = StatusMessage(
                "Nothing saved: no user_id or api_key was found in the fields.", isError = true,
            )
            return@launch
        }
        val userId = parsed.userId ?: current.userId
        val apiKey = parsed.apiKey ?: current.apiKey
        settingsRepo.setCredentials(userId, apiKey)
        _credentialsMessage.value = when {
            userId.isBlank() -> StatusMessage(
                "Saved the api_key, but no user_id was found. Enter your user_id: it's the number at the end of " +
                    "your profile page's URL on the site (…&s=profile&id=NUMBER).",
                isError = true,
            )
            apiKey.isBlank() -> StatusMessage(
                "Saved the user_id, but no api_key was found. Paste the api_key from the Options page.", isError = true,
            )
            else -> StatusMessage("Saved. Try a search now.", isError = false)
        }
    }

    fun addOverrideTag(tag: String) = launch {
        val clean = tag.trim().replace(' ', '_')
        if (clean.isNotEmpty()) userDataRepo.setOverrideTags(userData.value.overrideTags + clean)
    }

    fun removeOverrideTag(tag: String) = launch { userDataRepo.setOverrideTags(userData.value.overrideTags - tag) }

    fun addBlockedTag(tag: String) = launch {
        if (tag.isNotBlank()) userDataRepo.setBlockedTags(userData.value.blockedTags + tag)
    }

    fun removeBlockedTag(tag: String) = launch { userDataRepo.setBlockedTags(userData.value.blockedTags - tag) }

    fun setEthicalMode(on: Boolean) = launch { userDataRepo.setEthicalMode(on) }

    fun addEthicalTag(tag: String) = launch {
        if (tag.isNotBlank()) userDataRepo.setEthicalTags(userData.value.ethicalTags + tag)
    }

    fun removeEthicalTag(tag: String) = launch { userDataRepo.setEthicalTags(userData.value.ethicalTags - tag) }
    fun resetEthicalTags() = launch { userDataRepo.resetEthicalTags() }
    fun removeFavorite(tag: String) = launch { userDataRepo.toggleFavorite(tag) }
    fun clearLearnedData() = launch { userDataRepo.clearLearnedData() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
