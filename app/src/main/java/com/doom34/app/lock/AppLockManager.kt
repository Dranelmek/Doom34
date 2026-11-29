package com.doom34.app.lock

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.doom34.app.data.repo.SettingsRepository
import com.doom34.app.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App lock state (Settings → Privacy → Lock app). The app starts locked and locks again whenever the whole app goes
 * to the background. ProcessLifecycleOwner is used, so rotation and other config changes don't count. The UI only shows the
 * lock screen when the setting is on *and* [locked] is true. LockScreen calls [unlock] after a successful prompt.
 */
@Singleton
class AppLockManager @Inject constructor(
    settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : DefaultLifecycleObserver {

    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    @Volatile private var enabled = false

    init {
        scope.launch { settings.settings.collect { enabled = it.appLock } }
    }

    /** Call once from Application.onCreate (main thread). */
    fun start() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        if (enabled) _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }
}
