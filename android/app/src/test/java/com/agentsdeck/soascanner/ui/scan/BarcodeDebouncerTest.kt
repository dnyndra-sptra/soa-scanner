package com.agentsdeck.soascanner.ui.scan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeDebouncerTest {
    @Test
    fun first_scan_is_accepted_even_when_clock_is_small() {
        val debouncer = BarcodeDebouncer()
        // SystemClock.elapsedRealtime() bisa bernilai kecil; dulu first scan ditolak karena overflow.
        assertTrue(debouncer.accept("208405222", 1_000L, 1200))
        assertTrue(debouncer.accept("9906499", 4_000L, 1200))
        assertTrue(debouncer.accept("208121747", 0L, 1200))
    }

    @Test
    fun same_barcode_is_ignored_until_debounce_window_passes() {
        val debouncer = BarcodeDebouncer()
        assertTrue(debouncer.accept("208405222", 5_000L, 1200))
        assertFalse(debouncer.accept("208405222", 5_100L, 1200))
        assertFalse(debouncer.accept("208405222", 6_199L, 1200))
        assertTrue(debouncer.accept("208405222", 6_200L, 1200))
        assertFalse(debouncer.accept("208405222", 7_000L, 1200))
        assertTrue(debouncer.accept("208405222", 7_400L, 1200))
    }

    @Test
    fun different_barcode_is_accepted_immediately_and_window_is_configurable() {
        val debouncer = BarcodeDebouncer()
        assertTrue(debouncer.accept("A", 10_000L, 1200))
        assertTrue(debouncer.accept("B", 10_001L, 1200))
        assertTrue(debouncer.accept("A", 11_000L, 800))
        assertFalse(debouncer.accept("A", 11_500L, 800))
        assertTrue(debouncer.accept("A", 11_800L, 800))
    }
}
