package com.doom34.app.ui

import androidx.compose.runtime.compositionLocalOf
import com.doom34.app.data.repo.AppSettings

/**
 * The current settings, provided by MainActivity once DataStore has loaded. Screens read things like
 * `LocalAppSettings.current.gridColumns` from here instead of each injecting SettingsViewModel.
 */
val LocalAppSettings = compositionLocalOf { AppSettings() }

/**
 * True while the app-lock screen covers the app. Anything that would show through or play behind the cover checks
 * it: separate windows such as bottom sheets and dropdown menus, and video playback.
 */
val LocalAppLocked = compositionLocalOf { false }
