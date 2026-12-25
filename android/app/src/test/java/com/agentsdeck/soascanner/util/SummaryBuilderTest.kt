package com.agentsdeck.soascanner.util

import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryBuilderTest {
    @Test
    fun summary_lists_differences_notes_and_unknown_logs_but_not_unscanned_items() {
        val session = SessionEntity(id = 1, nama = "Transfer Order 0247", namaFile = "TO_0247_EDP.xlsx", tanggalImport = 1000L, status = "AKTIF")
        val items = listOf(
            TransferItemEntity(id = 1, sessionId = 1, noUrut = 1, skuId = "0012345", namaProduk = "PAPER ONE FC 75 GR A4", targetQty = 20, scannedQty = 20),
            TransferItemEntity(id = 2, sessionId = 1, noUrut = 2, skuId = "0045210", namaProduk = "BUKU TULIS SIDU 38 LBR", targetQty = 24, scannedQty = 18, note = "belum ketemu 6 pcs"),
            TransferItemEntity(id = 3, sessionId = 1, noUrut = 3, skuId = "0078402", namaProduk = "PULPEN STANDARD AE7", targetQty = 12, scannedQty = 13),
            TransferItemEntity(id = 4, sessionId = 1, noUrut = 4, skuId = "0051203", namaProduk = "JOYKO HIGHLIGHTER", targetQty = 12, scannedQty = 0)
        )
        val logs = listOf(
            ScanLogEntity(id = 1, sessionId = 1, transferItemId = null, rawBarcode = "0099112", namaProdukSnapshot = "Tidak ada di list EDP", deltaQty = 1, inputMode = "SCAN", multiplierDetail = null, timestamp = 0L)
        )
        val text = SummaryBuilder.build(session, items, logs)
        assertTrue(text.startsWith("REKAP Transfer Order 0247"))
        assertTrue(text.contains("PAS 1 · KURANG 1 · LEBIH 1 · BELUM 1"))
        assertTrue(text.contains("BUKU TULIS SIDU 38 LBR — 18/24 (kurang 6) · catatan: belum ketemu 6 pcs"))
        assertTrue(text.contains("PULPEN STANDARD AE7 — 13/12 (lebih 1)"))
        assertTrue(text.contains("TIDAK DI LIST (1):"))
        assertTrue(text.contains("0099112 (+1)"))
        assertFalse(text.contains("JOYKO HIGHLIGHTER — 0/12"))
    }
}
