package com.agentsdeck.soascanner.util

/** Normalisasi sku_id: trim, buang awalan apostrof Excel, buang akhiran ".0" (sel numerik Excel). */
object SkuNormalizer {
    private val TRAILING_ZERO = Regex("^\\d+\\.0+$")

    fun normalize(raw: String): String {
        var s = raw.trim()
        if (s.startsWith("'")) s = s.substring(1).trim()
        if (TRAILING_ZERO.matches(s)) s = s.substringBefore('.')
        return s
    }

    fun normalizeQty(raw: Int): Int = if (raw < 0) -raw else raw

    private val ISBN13 = Regex("^97[89]\\d{10}$")

    /**
     * Validasi barcode hasil kamera (modul Transfer Order): tolak kode acak / potongan barcode
     * (mis. sufiks harga "D1") yang bukan ID produk. ID produk diawali minimal 5 digit dan tidak
     * berupa ISBN-13 polos (978/979 tanpa sufiks toko) karena tidak ada di katalog.
     */
    fun isPlausibleScan(raw: String): Boolean {
        val v = normalize(raw)
        if (v.isEmpty() || v.length > 20) return false
        if (!v.all { it.isLetterOrDigit() }) return false
        val leadDigits = v.takeWhile { it.isDigit() }.length
        if (leadDigits < 5) return false
        if (ISBN13.matches(v)) return false
        return true
    }
}
