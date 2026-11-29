package com.doom34.app.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.doom34.app.data.api.CredentialsHolder
import com.doom34.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Simple app preferences. Feed/favorite tag data lives in [UserDataRepository] (JSON file) instead. */
data class AppSettings(
    val darkMode: Boolean = false,
    /** Columns in the post grid used by Search, Feed and Random. */
    val gridColumns: Int = 2,
    /** Scroll mode: images flow into each other in one continuous list. */
    val infiniteScroll: Boolean = false,
    /** Scroll mode (pager only): list the post's tags below the image, and tapping one searches it. */
    val showTagsInScroll: Boolean = true,
    /** Require the device's screen lock (PIN, pattern, password or biometrics) to open the app. See AppLockManager. */
    val appLock: Boolean = false,
    val userId: String = "",
    val apiKey: String = "",
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val credentials: CredentialsHolder,
    @ApplicationScope scope: CoroutineScope,
) {
    private val store = context.settingsDataStore

    val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            darkMode = p[DARK_MODE] ?: false,
            gridColumns = (p[GRID_COLUMNS] ?: 2).coerceIn(MIN_COLUMNS, MAX_COLUMNS),
            infiniteScroll = p[INFINITE_SCROLL] ?: false,
            showTagsInScroll = p[SHOW_TAGS] ?: true,
            appLock = p[APP_LOCK] ?: false,
            userId = p[USER_ID] ?: "",
            apiKey = p[API_KEY] ?: "",
        )
    }.distinctUntilChanged()

    init {
        // Keep the OkHttp interceptor's credentials current.
        scope.launch {
            settings.collect {
                credentials.userId = it.userId
                credentials.apiKey = it.apiKey
            }
        }
    }

    suspend fun setDarkMode(value: Boolean) = store.edit { it[DARK_MODE] = value }
    suspend fun setGridColumns(value: Int) = store.edit { it[GRID_COLUMNS] = value.coerceIn(MIN_COLUMNS, MAX_COLUMNS) }
    suspend fun setInfiniteScroll(value: Boolean) = store.edit { it[INFINITE_SCROLL] = value }
    suspend fun setShowTagsInScroll(value: Boolean) = store.edit { it[SHOW_TAGS] = value }
    suspend fun setAppLock(value: Boolean) = store.edit { it[APP_LOCK] = value }
    suspend fun setCredentials(userId: String, apiKey: String) = store.edit {
        it[USER_ID] = userId.trim()
        it[API_KEY] = apiKey.trim()
    }

    companion object {
        const val MIN_COLUMNS = 1
        const val MAX_COLUMNS = 4
        private val DARK_MODE = booleanPreferencesKey("dark_mode")
        private val GRID_COLUMNS = intPreferencesKey("grid_columns")
        private val INFINITE_SCROLL = booleanPreferencesKey("infinite_scroll")
        private val SHOW_TAGS = booleanPreferencesKey("show_tags_in_scroll")
        private val APP_LOCK = booleanPreferencesKey("app_lock")
        private val USER_ID = stringPreferencesKey("user_id")
        private val API_KEY = stringPreferencesKey("api_key")
    }
}
