package com.agentsdeck.soascanner.ui.scan

/**
 * Debounce barcode untuk pemindaian continuous.
 *
 * Aturan:
 *  - Satu frame hanya menghasilkan MAKSIMAL satu scan.
 *  - Barcode yang sama tidak dihitung ulang selama masih terlihat di kamera; harus hilang
 *    minimal [DEFAULT_RELEASE_MS] dan lewat [debounceMs] sejak scan terakhir.
 *  - Barcode lain yang terlihat di frame yang sama (mis. label produk dengan barcode ISBN + ID)
 *    dianggap bagian dari produk yang sama: dikunci sampai hilang dari kamera.
 *  - Setelah satu scan, ada cooldown [cooldownMs] sebelum barcode berikutnya diterima.
 *  - Bila beberapa kandidat baru terlihat bersamaan, utamakan yang bukan ISBN (978/979).
 */
class BarcodeDebouncer {
    private class Entry(var lastSeenMs: Long, var lastAcceptedMs: Long?)

    private val entries = HashMap<String, Entry>()
    private var hasAccepted = false
    private var lastAcceptAnyMs = 0L

    /**
     * Dipanggil untuk setiap frame. [values] = semua barcode yang terdeteksi di frame itu.
     * Mengembalikan satu barcode yang boleh diproses sebagai scan baru, atau null.
     */
    fun acceptFrame(
        values: Collection<String>,
        nowMs: Long,
        debounceMs: Int,
        releaseMs: Int = DEFAULT_RELEASE_MS,
        cooldownMs: Int = DEFAULT_COOLDOWN_MS
    ): String? {
        val seen = LinkedHashSet<String>()
        for (raw in values) {
            val v = raw.trim()
            if (v.isNotEmpty()) seen.add(v)
        }
        if (seen.isEmpty()) return null

        val eligible = ArrayList<String>(2)
        for (v in seen) {
            val e = entries[v]
            if (e == null) {
                entries[v] = Entry(nowMs, null)
                eligible.add(v)
            } else {
                val away = nowMs - e.lastSeenMs
                e.lastSeenMs = nowMs
                val lastAcc = e.lastAcceptedMs
                if (lastAcc == null) {
                    eligible.add(v)
                } else if (away >= releaseMs && nowMs - lastAcc >= debounceMs) {
                    eligible.add(v)
                }
            }
        }
        if (eligible.isEmpty()) return null
        if (hasAccepted && nowMs - lastAcceptAnyMs < cooldownMs) return null

        val pick = eligible.firstOrNull { !looksLikeIsbn(it) } ?: eligible.first()
        entries[pick]?.lastAcceptedMs = nowMs
        for (other in seen) {
            if (other == pick) continue
            val e = entries[other] ?: continue
            if (e.lastAcceptedMs == null) e.lastAcceptedMs = nowMs
        }
        hasAccepted = true
        lastAcceptAnyMs = nowMs
        return pick
    }

    fun clear() {
        entries.clear()
        hasAccepted = false
        lastAcceptAnyMs = 0L
    }

    private fun looksLikeIsbn(value: String): Boolean {
        val digits = value.takeWhile { it.isDigit() }
        return digits.length >= 13 && (digits.startsWith("978") || digits.startsWith("979"))
    }

    companion object {
        /** Lama barcode harus hilang dari pandangan sebelum bisa dihitung lagi. */
        const val DEFAULT_RELEASE_MS = 600
        /** Jeda setelah satu scan sebelum barcode lain (produk berikutnya) diterima. */
        const val DEFAULT_COOLDOWN_MS = 700
    }
}
