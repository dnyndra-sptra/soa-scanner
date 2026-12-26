package com.agentsdeck.soascanner.util

import org.junit.Assert.assertEquals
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
}
