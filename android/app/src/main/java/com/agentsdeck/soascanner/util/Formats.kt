package com.agentsdeck.soascanner.util

import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import com.agentsdeck.soascanner.model.ItemStatus
import java.time.Instant
import java.time.ZoneId

object Formats {
    private val BULAN = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    private fun two(n: Int): String = if (n < 10) "0$n" else n.toString()

    private fun zoned(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())

    fun timeHms(ms: Long): String {
        val t = zoned(ms)
        return "${two(t.hour)}:${two(t.minute)}:${two(t.second)}"
    }

    fun timeHm(ms: Long): String {
        val t = zoned(ms)
        return "${two(t.hour)}:${two(t.minute)}"
    }

    fun dateShort(ms: Long): String {
        val t = zoned(ms)
        return "${t.dayOfMonth} ${BULAN[t.monthValue - 1]} ${t.year}"
    }

    fun dateTime(ms: Long): String = "${dateShort(ms)}, ${timeHm(ms)}"

    fun badgeText(item: TransferItemEntity): String {
        val status = ItemStatus.of(item.scannedQty, item.targetQty)
        return when (status) {
            ItemStatus.PAS -> "PAS"
            ItemStatus.KURANG -> "KURANG ${item.targetQty - item.scannedQty}"
            ItemStatus.LEBIH -> "LEBIH +${item.scannedQty - item.targetQty}"
            ItemStatus.BELUM -> "BELUM"
            ItemStatus.TIDAK_DI_LIST -> "TIDAK DI LIST"
        }
    }

    fun deltaLabel(log: ScanLogEntity): String =
        "+${log.deltaQty}" + if (!log.multiplierDetail.isNullOrBlank()) " (${log.multiplierDetail})" else ""
}

object SummaryBuilder {
    /** Ringkasan selisih siap kirim ke WhatsApp / chat. */
    fun build(session: SessionEntity, items: List<TransferItemEntity>, logs: List<ScanLogEntity>): String {
        val sorted = items.sortedWith(compareBy<TransferItemEntity> { it.noUrut }.thenBy { it.id })
        val pas = sorted.count { it.scannedQty == it.targetQty && it.targetQty > 0 }
        val kurang = sorted.count { it.scannedQty > 0 && it.scannedQty < it.targetQty }
        val lebih = sorted.count { it.scannedQty > it.targetQty }
        val belum = sorted.count { it.scannedQty == 0 }
        val unknown = logs.filter { it.transferItemId == null }.sortedByDescending { it.timestamp }

        val sb = StringBuilder()
        sb.append("REKAP ").append(session.nama).append('\n')
        sb.append(session.namaFile).append(" · ").append(sorted.size).append(" item\n")
        sb.append("PAS ").append(pas).append(" · KURANG ").append(kurang)
            .append(" · LEBIH ").append(lebih).append(" · BELUM ").append(belum).append("\n")

        sb.append("\nSELISIH:\n")
        val diffs = sorted.filter { it.scannedQty > 0 && it.scannedQty != it.targetQty }
        if (diffs.isEmpty()) {
            sb.append("- Tidak ada selisih qty.\n")
        } else {
            for (it in diffs) {
                val info = if (it.scannedQty < it.targetQty) "kurang ${it.targetQty - it.scannedQty}" else "lebih ${it.scannedQty - it.targetQty}"
                sb.append("- #").append(it.noUrut).append(' ').append(it.skuId).append(' ').append(it.namaProduk)
                    .append(" — ").append(it.scannedQty).append('/').append(it.targetQty)
                    .append(" (").append(info).append(')')
                if (!it.note.isNullOrBlank()) sb.append(" · catatan: ").append(it.note)
                sb.append('\n')
            }
        }

        if (unknown.isNotEmpty()) {
            sb.append("\nTIDAK DI LIST (").append(unknown.size).append("):\n")
            for (l in unknown) {
                sb.append("- ").append(l.rawBarcode).append(" (+").append(l.deltaQty).append(") ")
                    .append(Formats.timeHms(l.timestamp)).append('\n')
            }
        }

        val extraNotes = sorted.filter {
            it.scannedQty == it.targetQty && !it.note.isNullOrBlank()
        } + sorted.filter { it.scannedQty == 0 && !it.note.isNullOrBlank() }
        if (extraNotes.isNotEmpty()) {
            sb.append("\nCATATAN:\n")
            for (it in extraNotes) {
                sb.append("- #").append(it.noUrut).append(' ').append(it.namaProduk).append(" — ").append(it.note).append('\n')
            }
        }
        return sb.toString().trim()
    }
}
