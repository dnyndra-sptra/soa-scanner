package com.agentsdeck.soascanner.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("soa_settings", Context.MODE_PRIVATE)

    private val _debounceMs = MutableStateFlow(prefs.getInt(KEY_DEBOUNCE, 1200))
    val debounceMs: StateFlow<Int> = _debounceMs.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean(KEY_KEEP_ON, true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    fun setDebounceMs(ms: Int) {
        prefs.edit().putInt(KEY_DEBOUNCE, ms).apply()
        _debounceMs.value = ms
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _soundEnabled.value = enabled
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_ON, enabled).apply()
        _keepScreenOn.value = enabled
    }

    companion object {
        const val KEY_DEBOUNCE = "debounce_ms"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_KEEP_ON = "keep_screen_on"
        val DEBOUNCE_OPTIONS = listOf(800, 1200, 2000)
    }
}
