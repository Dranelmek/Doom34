package com.doom34.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.doom34.app.data.repo.AppSettings
import com.doom34.app.data.repo.SettingsRepository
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
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(AppSettings())
            Doom34Theme(darkTheme = settings.darkMode) {
                Doom34NavHost()
            }
        }
    }
}
