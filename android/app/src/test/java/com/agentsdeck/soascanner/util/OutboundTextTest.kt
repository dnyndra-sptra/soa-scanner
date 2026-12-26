package com.agentsdeck.soascanner.util

import com.agentsdeck.soascanner.data.OutboundPivotRow
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class OutboundTextTest {
    @Test fun summary_lists_pivot_and_missing_names() {
        val session = OutboundSessionEntity(id = 1, judul = "Transfer Order 25 Des", autoLookupEnabled = true, tanggalBuat = 0, status = "AKTIF")
        val rows = listOf(
            OutboundPivotRow("100", "PAPER ONE", 5, 2),
            OutboundPivotRow("200", "-", 1, 1)
        )
        val text = OutboundSummaryText.build(session, rows, 3)
        assertTrue(text.startsWith("TRANSFER ORDER — Transfer Order 25 Des"))
        assertTrue(text.contains("2 SKU · 6 pcs · 3 transaksi"))
        assertTrue(text.contains("1. 100 — PAPER ONE — 5 pcs (2×)"))
        assertTrue(text.contains("2. 200 — - — 1 pcs (1×)"))
        assertTrue(text.contains("1 SKU belum ada nama produknya."))
    }
}
