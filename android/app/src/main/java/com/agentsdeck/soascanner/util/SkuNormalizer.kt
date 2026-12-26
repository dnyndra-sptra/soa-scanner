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
}
