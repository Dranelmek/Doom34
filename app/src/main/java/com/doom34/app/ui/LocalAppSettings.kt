package com.doom34.app.ui

import androidx.compose.runtime.compositionLocalOf
import com.doom34.app.data.repo.AppSettings

/**
 * The current settings, provided by MainActivity once DataStore has loaded. Screens read things like
 * `LocalAppSettings.current.gridColumns` from here instead of each injecting SettingsViewModel.
 */
val LocalAppSettings = compositionLocalOf { AppSettings() }
