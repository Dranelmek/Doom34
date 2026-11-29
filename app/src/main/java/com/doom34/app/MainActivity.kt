package com.doom34.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.data.repo.SettingsRepository
import com.doom34.app.ui.LocalAppSettings
import com.doom34.app.ui.navigation.Doom34NavHost
import com.doom34.app.ui.theme.Doom34Theme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Render nothing until settings have loaded (a few ms), so there's no light→dark flash
            // and no "no API key" hint flashing up.
            val settings: AppSettings? by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            settings?.let { s ->
                CompositionLocalProvider(LocalAppSettings provides s) {
                    Doom34Theme(darkTheme = s.darkMode) {
                        Doom34NavHost()
                    }
                }
            }
        }
    }
}
