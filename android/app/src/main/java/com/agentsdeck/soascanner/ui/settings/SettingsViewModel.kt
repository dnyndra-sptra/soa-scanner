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
    val lookupStoreNumber: StateFlow<String> = container.settings.lookupStoreNumber
    val lookupEntity: StateFlow<String> = container.settings.lookupEntity
    val lookupBaseUrl: StateFlow<String> = container.settings.lookupBaseUrl

    fun setDebounce(ms: Int) = container.settings.setDebounceMs(ms)
    fun setSoundEnabled(enabled: Boolean) = container.settings.setSoundEnabled(enabled)
    fun setKeepScreenOn(enabled: Boolean) = container.settings.setKeepScreenOn(enabled)
    fun setLookupStoreNumber(value: String) = container.settings.setLookupStoreNumber(value)
    fun setLookupEntity(value: String) = container.settings.setLookupEntity(value)
    fun setLookupBaseUrl(value: String) = container.settings.setLookupBaseUrl(value)

    fun resetActiveSession(onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(container.repository.resetLatestActive()) }
    }

    fun deleteAllSessions(onDone: () -> Unit) {
        viewModelScope.launch {
            container.repository.deleteAllSessions()
            container.outboundRepository.deleteAll(clearCache = true)
            onDone()
        }
    }
}
