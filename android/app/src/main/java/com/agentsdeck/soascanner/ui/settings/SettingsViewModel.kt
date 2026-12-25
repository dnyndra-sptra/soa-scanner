package com.agentsdeck.soascanner.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as SoaApp).container

    val debounceMs: StateFlow<Int> = container.settings.debounceMs
    val soundEnabled: StateFlow<Boolean> = container.settings.soundEnabled
    val keepScreenOn: StateFlow<Boolean> = container.settings.keepScreenOn

    fun setDebounce(ms: Int) = container.settings.setDebounceMs(ms)
    fun setSoundEnabled(enabled: Boolean) = container.settings.setSoundEnabled(enabled)
    fun setKeepScreenOn(enabled: Boolean) = container.settings.setKeepScreenOn(enabled)

    fun resetActiveSession(onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(container.repository.resetLatestActive()) }
    }

    fun deleteAllSessions(onDone: () -> Unit) {
        viewModelScope.launch {
            container.repository.deleteAllSessions()
            onDone()
        }
    }
}
