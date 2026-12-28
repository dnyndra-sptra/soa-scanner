package com.agentsdeck.soascanner.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkuNormalizerTest {
    @Test fun trims_and_keeps_leading_zero() {
        assertEquals("0012345", SkuNormalizer.normalize("  0012345 "))
        assertEquals("208405222", SkuNormalizer.normalize("208405222"))
    }

    @Test fun strips_excel_trailing_zero_and_apostrophe() {
        assertEquals("12345", SkuNormalizer.normalize("12345.0"))
        assertEquals("12345", SkuNormalizer.normalize("'12345"))
        assertEquals("0012345", SkuNormalizer.normalize("'0012345.00 "))
    }

    @Test fun keeps_non_numeric_sku_and_blank() {
        assertEquals("DUP-1", SkuNormalizer.normalize(" DUP-1 "))
        assertEquals("", SkuNormalizer.normalize("   "))
        assertEquals("9786024246945D1", SkuNormalizer.normalize("9786024246945D1"))
    }

    @Test fun qty_negative_becomes_positive() {
        assertEquals(1, SkuNormalizer.normalizeQty(-1))
        assertEquals(7, SkuNormalizer.normalizeQty(7))
    }

    @Test fun plausible_scan_rejects_random_addon_and_bare_isbn() {
        // ID produk valid (numeric / ISBN + sufiks toko)
        assertTrue(SkuNormalizer.isPlausibleScan("208405222"))
        assertTrue(SkuNormalizer.isPlausibleScan(" 9906499 "))
        assertTrue(SkuNormalizer.isPlausibleScan("9786024246945D1"))
        assertTrue(SkuNormalizer.isPlausibleScan("4901681510375"))
        // kode acak / sufiks harga / ISBN polos ditolak
        assertFalse(SkuNormalizer.isPlausibleScan("D1"))
        assertFalse(SkuNormalizer.isPlausibleScan("1234"))
        assertFalse(SkuNormalizer.isPlausibleScan("9786024246945"))
        assertFalse(SkuNormalizer.isPlausibleScan("https://contoh.id/qr/12345"))
        assertFalse(SkuNormalizer.isPlausibleScan(""))
        assertFalse(SkuNormalizer.isPlausibleScan("208405222-ABCDEFGHIJKLMNO"))
    }
}
