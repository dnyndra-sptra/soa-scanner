package com.agentsdeck.soascanner.ui.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeDebouncerTest {
    private val empty = emptyList<String>()

    @Test
    fun first_scan_is_accepted_even_when_clock_is_small() {
        val debouncer = BarcodeDebouncer()
        // SystemClock.elapsedRealtime() bisa bernilai kecil; dulu first scan ditolak karena overflow.
        assertEquals(listOf("208405222"), debouncer.acceptFrame(listOf("208405222"), 1_000L, 1200))
        assertEquals(listOf("9906499"), debouncer.acceptFrame(listOf("9906499"), 4_000L, 1200))
        assertEquals(listOf("208121747"), debouncer.acceptFrame(listOf("208121747"), 0L, 1200))
    }

    @Test
    fun barcode_held_in_front_of_camera_is_never_counted_twice() {
        // Regresi: dulu barcode yang ditahan di depan kamera dihitung ulang tiap debounceMs
        // (1 barang ter-scan 3–4× dalam beberapa detik).
        val debouncer = BarcodeDebouncer()
        assertEquals(listOf("208405222"), debouncer.acceptFrame(listOf("208405222"), 5_000L, 1200))
        // tetap terlihat tiap frame (100 ms) selama 15 detik — tidak boleh ada scan baru,
        // walau debounce 1200 ms sudah terlewati berkali-kali
        for (t in 5_100L..20_000L step 100L) {
            assertEquals("frame t=$t", empty, debouncer.acceptFrame(listOf("208405222"), t, 1200))
        }
        assertEquals(empty, debouncer.acceptFrame(listOf("208405222"), 20_100L, 1200))
    }

    @Test
    fun same_barcode_counts_again_after_leaving_view_long_enough() {
        val debouncer = BarcodeDebouncer()
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        // hilang dari kamera beberapa frame
        assertEquals(empty, debouncer.acceptFrame(empty, 5_200L, 1200))
        assertEquals(empty, debouncer.acceptFrame(empty, 5_500L, 1200))
        // muncul lagi setelah 1,4 dtk hilang dan 1,5 dtk sejak scan terakhir → boleh
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 6_500L, 1200))
        // dan langsung terkunci lagi selama masih di depan kamera
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 6_600L, 1200))
    }

    @Test
    fun quick_reappearance_is_ignored_until_release_and_debounce_pass() {
        val debouncer = BarcodeDebouncer()
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        // muncul lagi baru 400 ms setelah terakhir terlihat (< release 600 ms) → tolak
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 5_500L, 1200))
        // hilang 600 ms (sejak terakhir terlihat) tapi baru 1,1 dtk sejak scan terakhir
        // (< debounce 1200 ms) → tolak
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 6_100L, 1200))
        // hilang lagi 700 ms dan sudah 1,8 dtk sejak scan terakhir → boleh
        assertEquals(empty, debouncer.acceptFrame(empty, 6_200L, 1200))
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 6_800L, 1200))
        // debounce lebih pendek dihormati (setting "Cepat" 800 ms)
        assertEquals(empty, debouncer.acceptFrame(empty, 6_900L, 800))
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 7_550L, 800)) // baru 750 ms sejak scan
        assertEquals(empty, debouncer.acceptFrame(empty, 7_600L, 800))
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 8_300L, 800))
    }

    @Test
    fun different_barcodes_in_one_frame_are_counted_once_each() {
        val debouncer = BarcodeDebouncer()
        assertEquals(listOf("A", "B"), debouncer.acceptFrame(listOf("A", "B"), 10_000L, 1200))
        assertEquals(empty, debouncer.acceptFrame(listOf("A", "B"), 10_100L, 1200))
        assertEquals(empty, debouncer.acceptFrame(listOf("A", "B", "A"), 10_200L, 1200))
        // duplikat dalam satu frame tidak dihitung dua kali
        val fresh = BarcodeDebouncer()
        assertEquals(listOf("C"), fresh.acceptFrame(listOf("C", "C", " "), 1_000L, 1200))
    }

    @Test
    fun clear_resets_presence_memory() {
        val debouncer = BarcodeDebouncer()
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 5_000L, 1200))
        assertEquals(empty, debouncer.acceptFrame(listOf("A"), 5_100L, 1200))
        debouncer.clear()
        assertEquals(listOf("A"), debouncer.acceptFrame(listOf("A"), 5_150L, 1200))
        assertTrue(debouncer.acceptFrame(empty, 5_200L, 1200).isEmpty())
    }
}
