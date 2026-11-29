package com.doom34.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.doom34.app.data.api.CredentialParser
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.data.repo.SettingsRepository
import com.doom34.app.data.repo.UserData
import com.doom34.app.data.repo.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val userDataRepo: UserDataRepository,
) : ViewModel() {

    val settings: Flow<AppSettings> = settingsRepo.settings
    val userData: StateFlow<UserData> = userDataRepo.data

    fun setDarkMode(value: Boolean) = launch { settingsRepo.setDarkMode(value) }
    fun setGridColumns(value: Int) = launch { settingsRepo.setGridColumns(value) }
    fun setInfiniteScroll(value: Boolean) = launch { settingsRepo.setInfiniteScroll(value) }
    /** Also accepts the whole `&api_key=…&user_id=…` line from the site's Options page pasted into either field. */
    fun saveCredentials(userId: String, apiKey: String) = launch {
        val pasted = CredentialParser.parse(userId) ?: CredentialParser.parse(apiKey)
        if (pasted != null) {
            settingsRepo.setCredentials(pasted.userId, pasted.apiKey)
        } else {
            settingsRepo.setCredentials(userId, apiKey)
        }
    }

    fun addOverrideTag(tag: String) = launch {
        val clean = tag.trim().replace(' ', '_')
        if (clean.isNotEmpty()) userDataRepo.setOverrideTags(userData.value.overrideTags + clean)
    }

    fun removeOverrideTag(tag: String) = launch { userDataRepo.setOverrideTags(userData.value.overrideTags - tag) }
    fun removeFavorite(tag: String) = launch { userDataRepo.toggleFavorite(tag) }
    fun clearLearnedData() = launch { userDataRepo.clearLearnedData() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
