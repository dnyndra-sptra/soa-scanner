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

    // Lookup nama produk (API Gramedia SOA Mobile). Store number / entity bukan password —
    // API-nya terbuka; tidak ada username, password, atau captcha yang disimpan di app.
    private val _lookupStoreNumber = MutableStateFlow(
        prefs.getString(KEY_LOOKUP_STORE, DEFAULT_STORE_NUMBER)?.ifBlank { DEFAULT_STORE_NUMBER } ?: DEFAULT_STORE_NUMBER
    )
    val lookupStoreNumber: StateFlow<String> = _lookupStoreNumber.asStateFlow()

    private val _lookupEntity = MutableStateFlow(
        prefs.getString(KEY_LOOKUP_ENTITY, DEFAULT_ENTITY)?.ifBlank { DEFAULT_ENTITY } ?: DEFAULT_ENTITY
    )
    val lookupEntity: StateFlow<String> = _lookupEntity.asStateFlow()

    private val _lookupBaseUrl = MutableStateFlow(
        prefs.getString(KEY_LOOKUP_BASE_URL, DEFAULT_LOOKUP_BASE_URL)?.ifBlank { DEFAULT_LOOKUP_BASE_URL } ?: DEFAULT_LOOKUP_BASE_URL
    )
    val lookupBaseUrl: StateFlow<String> = _lookupBaseUrl.asStateFlow()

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

    fun setLookupStoreNumber(value: String) {
        val clean = value.trim().take(20).ifEmpty { DEFAULT_STORE_NUMBER }
        prefs.edit().putString(KEY_LOOKUP_STORE, clean).apply()
        _lookupStoreNumber.value = clean
    }

    fun setLookupEntity(value: String) {
        val clean = value.trim().take(16).ifEmpty { DEFAULT_ENTITY }
        prefs.edit().putString(KEY_LOOKUP_ENTITY, clean).apply()
        _lookupEntity.value = clean
    }

    fun setLookupBaseUrl(value: String) {
        var clean = value.trim().take(160)
        if (clean.isNotEmpty() && !clean.endsWith("/")) clean += "/"
        if (clean.isEmpty()) clean = DEFAULT_LOOKUP_BASE_URL
        prefs.edit().putString(KEY_LOOKUP_BASE_URL, clean).apply()
        _lookupBaseUrl.value = clean
    }

    companion object {
        const val KEY_DEBOUNCE = "debounce_ms"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_KEEP_ON = "keep_screen_on"
        const val KEY_LOOKUP_STORE = "lookup_store_number"
        const val KEY_LOOKUP_ENTITY = "lookup_entity"
        const val KEY_LOOKUP_BASE_URL = "lookup_base_url"
        val DEBOUNCE_OPTIONS = listOf(800, 1200, 2000)

        const val DEFAULT_STORE_NUMBER = "10372"
        const val DEFAULT_ENTITY = "gam"
        const val DEFAULT_LOOKUP_BASE_URL = "https://soaapps.gramedia.id/api/soa/v1/"
    }
}
