package com.agentsdeck.soascanner.ui.scan

/**
 * Debounce barcode untuk pemindaian continuous.
 *
 * Barcode yang sama TIDAK dihitung ulang selama masih terlihat di kamera. Kemunculan
 * baru dihitung hanya setelah barcode hilang dari pandangan minimal [DEFAULT_RELEASE_MS]
 * (dan tetap menunggu [debounceMs] sejak scan terakhir). Dulu barcode yang ditahan di
 * depan kamera dihitung ulang tiap [debounceMs] → satu barang bisa ter-scan 3–4×.
 */
class BarcodeDebouncer {
    private class Entry(var lastSeenMs: Long, var lastAcceptedMs: Long)

    private val entries = HashMap<String, Entry>()

    /**
     * Dipanggil untuk setiap frame. [values] = semua barcode yang terdeteksi di frame itu
     * (boleh kosong). Mengembalikan barcode yang boleh diproses sebagai scan baru.
     */
    fun acceptFrame(
        values: Collection<String>,
        nowMs: Long,
        debounceMs: Int,
        releaseMs: Int = DEFAULT_RELEASE_MS
    ): List<String> {
        val accepted = ArrayList<String>(values.size)
        for (raw in values) {
            val value = raw.trim()
            if (value.isEmpty() || accepted.contains(value)) continue
            val entry = entries[value]
            if (entry == null) {
                entries[value] = Entry(nowMs, nowMs)
                accepted.add(value)
                continue
            }
            val awayMs = nowMs - entry.lastSeenMs
            val sinceAcceptMs = nowMs - entry.lastAcceptedMs
            entry.lastSeenMs = nowMs
            if (awayMs >= releaseMs && sinceAcceptMs >= debounceMs) {
                entry.lastAcceptedMs = nowMs
                accepted.add(value)
            }
        }
        return accepted
    }

    fun clear() {
        entries.clear()
    }

    companion object {
        /** Lama barcode harus hilang dari pandangan sebelum bisa dihitung lagi. */
        const val DEFAULT_RELEASE_MS = 600
    }
}
