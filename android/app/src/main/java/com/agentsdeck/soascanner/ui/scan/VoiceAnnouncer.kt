package com.agentsdeck.soascanner.ui.scan

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voice-over hasil scan (TTS Bahasa Indonesia). Inisialisasi async: teks yang datang sebelum
 * mesin siap disimpan dan diucapkan begitu siap. Gagal TTS tidak pernah mengganggu alur scan.
 */
class VoiceAnnouncer(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        try {
                            val res = engine.setLanguage(Locale("id", "ID"))
                            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                                engine.language = Locale.getDefault()
                            }
                            engine.setSpeechRate(1.05f)
                        } catch (_: Exception) {
                        }
                    }
                    ready = true
                    pending?.let { text ->
                        pending = null
                        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "scan")
                    }
                }
            }
        } catch (_: Exception) {
            tts = null
        }
    }

    fun announce(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!ready) {
            pending = clean
            return
        }
        try {
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "scan")
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ready = false
        pending = null
    }
}
