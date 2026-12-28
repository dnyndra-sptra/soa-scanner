package com.agentsdeck.soascanner.ui.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeDebouncerTest {
    private val empty = emptyList<String>()

    @Test
    fun first_scan_is_accepted_even_when_clock_is_small() {
        val debouncer = BarcodeDebouncer()
        // clock kecil (elapsedRealtime bisa mulai dari 0) — scan pertama tetap diterima
        assertEquals("208405222", debouncer.acceptFrame(listOf("208405222"), 0L, 1200))
        assertEquals("9906499", debouncer.acceptFrame(listOf("9906499"), 1_000L, 1200))
        assertEquals("208121747", debouncer.acceptFrame(listOf("208121747"), 4_000L, 1200))
    }

    @Test
    fun barcode_held_in_front_of_camera_is_never_counted_twice() {
        val debouncer = BarcodeDebouncer()
        assertEquals("208405222", debouncer.acceptFrame(listOf("208405222"), 5_000L, 1200))
        for (ms in 5_100L..20_000L step 100L) {
            assertNull("frame t=$ms", debouncer.acceptFrame(listOf("208405222"), ms, 1200))
        }
    }

    @Test
    fun two_barcodes_in_one_frame_scan_only_once_and_prefer_non_isbn() {
        // Label produk dengan barcode ISBN (EAN-13 978…) + barcode ID: yang di-scan hanya ID.
        val debouncer = BarcodeDebouncer()
        assertEquals("208405222", debouncer.acceptFrame(listOf("9786024246945", "208405222"), 1_000L, 1200))
        // keduanya masih terlihat di frame berikutnya → tidak ada scan baru
        for (ms in 1_100L..4_000L step 100L) {
            assertNull(debouncer.acceptFrame(listOf("9786024246945", "208405222"), ms, 1200))
        }
    }

    @Test
    fun only_one_barcode_per_frame_and_other_barcodes_locked_until_they_leave() {
        val debouncer = BarcodeDebouncer()
        assertEquals("A", debouncer.acceptFrame(listOf("A", "B"), 10_000L, 1200))
        // B (barcode lain di frame yang sama) terkunci selama masih terlihat
        for (ms in 10_100L..12_000L step 100L) {
            assertNull(debouncer.acceptFrame(listOf("A", "B"), ms, 1200))
        }
        // barcode C produk berikutnya muncul saat A/B masih di depan kamera → ditahan cooldown dulu
        assertNull(debouncer.acceptFrame(listOf("C"), 10_300L, 1200))
        // setelah cooldown lewat (700 ms sejak scan terakhir) C boleh masuk walau masih terlihat
        assertEquals("C", debouncer.acceptFrame(listOf("C"), 10_800L, 1200))
    }

    @Test
    fun same_barcode_counts_again_after_leaving_view_long_enough() {
        val debouncer = BarcodeDebouncer()
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        assertNull(debouncer.acceptFrame(empty, 5_200L, 1200))
        assertNull(debouncer.acceptFrame(empty, 5_500L, 1200))
        // muncul lagi setelah 1,4 dtk hilang dan 1,5 dtk sejak scan terakhir → boleh
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 6_500L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 6_600L, 1200))
    }

    @Test
    fun quick_reappearance_is_ignored_until_release_and_debounce_pass() {
        val debouncer = BarcodeDebouncer()
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 5_500L, 1200))
        // hilang 600 ms tapi baru 1,1 dtk sejak scan terakhir (< debounce 1200 ms) → tolak
        assertNull(debouncer.acceptFrame(listOf("A"), 6_100L, 1200))
        assertNull(debouncer.acceptFrame(empty, 6_200L, 1200))
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 6_800L, 1200))
        // debounce lebih pendek dihormati (setting "Cepat" 800 ms)
        assertNull(debouncer.acceptFrame(empty, 6_900L, 800))
        assertNull(debouncer.acceptFrame(listOf("A"), 7_550L, 800)) // baru 750 ms sejak scan
        assertNull(debouncer.acceptFrame(empty, 7_600L, 800))
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 8_300L, 800))
    }

    @Test
    fun duplicate_values_in_one_frame_are_counted_once() {
        val debouncer = BarcodeDebouncer()
        assertEquals("C", debouncer.acceptFrame(listOf("C", "C", " "), 1_000L, 1200))
        assertNull(debouncer.acceptFrame(listOf("C"), 1_100L, 1200))
    }

    @Test
    fun clear_resets_presence_memory() {
        val debouncer = BarcodeDebouncer()
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        debouncer.clear()
        assertEquals("A", debouncer.acceptFrame(listOf("A"), 5_150L, 1200))
        assertNull(debouncer.acceptFrame(listOf("A"), 5_200L, 1200))
    }
}
