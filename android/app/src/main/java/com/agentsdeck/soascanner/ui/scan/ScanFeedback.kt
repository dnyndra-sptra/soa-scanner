package com.agentsdeck.soascanner.ui.scan

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.agentsdeck.soascanner.model.ItemStatus

/** Bunyi + getar berbeda untuk tiap status scan (PRD 3.4). */
class ScanFeedback(context: Context) {
    private val appContext = context.applicationContext
    private val tone: ToneGenerator? = try {
        // Volume tone maksimum (100) + nada diperpanjang supaya terdengar jelas di area sibuk.
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    } catch (_: Exception) {
        null
    }
    private val handler = Handler(Looper.getMainLooper())
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun play(status: ItemStatus) {
        when (status) {
            ItemStatus.KURANG -> {
                beep(ToneGenerator.TONE_PROP_BEEP, 150)
                vibrate(longArrayOf(0, 35))
            }
            ItemStatus.PAS -> {
                beep(ToneGenerator.TONE_PROP_ACK, 180)
                vibrate(longArrayOf(0, 18))
            }
            ItemStatus.LEBIH -> {
                beep(ToneGenerator.TONE_PROP_BEEP, 65)
                handler.postDelayed({ beep(ToneGenerator.TONE_PROP_BEEP, 65) }, 110)
                vibrate(longArrayOf(0, 45, 70, 45))
            }
            ItemStatus.TIDAK_DI_LIST -> {
                beep(ToneGenerator.TONE_PROP_NACK, 400)
                vibrate(longArrayOf(0, 260))
            }
            ItemStatus.BELUM -> Unit
        }
    }

    /** Umpan balik modul Transfer Order: nada beda untuk SKU baru vs SKU yang sama. */
    fun playOutbound(newSku: Boolean) {
        if (newSku) {
            beep(ToneGenerator.TONE_PROP_ACK, 190)
            vibrate(longArrayOf(0, 22))
        } else {
            beep(ToneGenerator.TONE_PROP_BEEP, 120)
            vibrate(longArrayOf(0, 12))
        }
    }

    private fun beep(type: Int, durationMs: Int) {
        try {
            tone?.startTone(type, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun vibrate(pattern: LongArray) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (_: Exception) {
        }
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        try {
            tone?.release()
        } catch (_: Exception) {
        }
    }
}
