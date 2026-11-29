package com.doom34.app

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.data.repo.SettingsRepository
import com.doom34.app.lock.AppLockManager
import com.doom34.app.lock.LockScreen
import com.doom34.app.ui.LocalAppLocked
import com.doom34.app.ui.LocalAppSettings
import com.doom34.app.ui.navigation.Doom34NavHost
import com.doom34.app.ui.theme.Doom34Theme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** A FragmentActivity (not a plain ComponentActivity) because the system lock prompt (BiometricPrompt) needs one. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var appLock: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Render nothing until settings have loaded (a few ms), so there's no light→dark flash, no "no API key"
            // hint flashing up, and nothing visible before the app lock decides whether to cover the app.
            val settings: AppSettings? by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val locked by appLock.locked.collectAsStateWithLifecycle()
            settings?.let { s ->
                val showLock = s.appLock && locked

                // With the lock on, hide the app's content in the recent apps screen (Android 13+). Screenshots still work.
                LaunchedEffect(s.appLock) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!s.appLock)
                }

                CompositionLocalProvider(LocalAppSettings provides s, LocalAppLocked provides showLock) {
                    Doom34Theme(darkTheme = s.darkMode) {
                        Box {
                            // Stays composed under the lock screen, so unlocking returns you exactly where you were.
                            Doom34NavHost()
                            if (showLock) LockScreen(onUnlocked = appLock::unlock)
                        }
                    }
                }
            }
        }
    }
}
