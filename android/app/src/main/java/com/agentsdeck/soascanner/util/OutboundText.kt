package com.agentsdeck.soascanner.util

import com.agentsdeck.soascanner.data.OutboundPivotRow
import com.agentsdeck.soascanner.data.OutboundSessionEntity

object OutboundSummaryText {
    /** Ringkasan teks siap kirim (WhatsApp / email) untuk sesi Transfer Order. */
    fun build(session: OutboundSessionEntity, rows: List<OutboundPivotRow>, logCount: Int): String {
        val sb = StringBuilder()
        val totalQty = rows.sumOf { it.totalQty }
        sb.append("TRANSFER ORDER — ").append(session.judul).append('\n')
        sb.append(Formats.dateTime(session.tanggalBuat)).append(" · ")
            .append(rows.size).append(" SKU · ").append(totalQty).append(" pcs · ")
            .append(logCount).append(" transaksi\n")
        sb.append("\nREKAP PER SKU (urut SKU):\n")
        rows.forEachIndexed { i, r ->
            sb.append(i + 1).append(". ").append(r.skuId).append(" — ").append(r.namaProduk)
                .append(" — ").append(r.totalQty).append(" pcs (").append(r.jumlahTransaksi).append("×)\n")
        }
        val missing = rows.count { it.namaProduk.isBlank() || it.namaProduk == "-" }
        if (missing > 0) {
            sb.append('\n').append(missing).append(" SKU belum ada nama produknya.\n")
        }
        return sb.toString().trim()
    }
}
