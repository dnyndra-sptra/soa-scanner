package com.agentsdeck.soascanner.ui.scan

/**
 * Debounce barcode yang sama (PRD 3.2): nilai yang sama dihitung lagi setelah [debounceMs] milik.
 * Tidak memakai sentinel Long.MIN_VALUE agar `now - last` tidak overflow pada pemindaian pertama.
 */
class BarcodeDebouncer {
    private val lastSeen = HashMap<String, Long>()

    fun accept(value: String, nowMs: Long, debounceMs: Int): Boolean {
        val last = lastSeen[value]
        if (last != null && nowMs - last in 0 until debounceMs.toLong()) return false
        lastSeen[value] = nowMs
        return true
    }

    fun clear() = lastSeen.clear()
}
