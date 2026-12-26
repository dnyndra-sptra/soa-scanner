package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.data.OutboundPivotRow
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class OutboundExportData(
    val judul: String,
    val tanggal: Long,
    val rows: List<OutboundPivotRow>,
    val logs: List<OutboundLogEntity>
) {
    val totalQty: Int get() = rows.sumOf { it.totalQty }
    val uniqueSku: Int get() = rows.size
    val missingName: Int get() = rows.count { it.namaProduk.isBlank() || it.namaProduk == "-" }
}

enum class ExportFormat(
    val label: String,
    val shortLabel: String,
    val ext: String,
    val mime: String,
    val note: String
) {
    XLSX("Excel", "XLSX", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Sheet Rekap + Log Detail"),
    DOCX("Word", "DOCX", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "Tabel rekap + log detail"),
    PPTX("PowerPoint", "PPTX", "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "Slide tabel, paginasi otomatis"),
    PDF("PDF", "PDF", "pdf", "application/pdf", "Paginasi otomatis, header tabel berulang")
}

object ExportNames {
    fun fileBase(judul: String, now: Long): String {
        val clean = judul.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_').take(40).ifEmpty { "transfer_order" }
        val t = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
        val stamp = String.format(Locale.US, "%04d%02d%02d_%02d%02d", t.year, t.monthValue, t.dayOfMonth, t.hour, t.minute)
        return "rekap_${clean}_$stamp"
    }

    fun fileName(judul: String, format: ExportFormat, now: Long): String = fileBase(judul, now) + "." + format.ext

    /** Nama file yang aman untuk Simpan/Bagikan: dipakai apa adanya dari nama sesi (bisa diedit user). */
    fun fileNameFor(name: String, format: ExportFormat): String = safe(name) + "." + format.ext

    /** Bersihkan karakter yang tidak sah untuk nama file; kosong → "Transfer Order". */
    fun safe(judul: String): String {
        val clean = judul.trim()
            .replace(':', '.')
            .replace(Regex("[\\\\/*?\"<>|]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim().trim('.').take(80)
        return clean.ifEmpty { "Transfer Order" }
    }
}

object ExportWriter {
    fun write(format: ExportFormat, data: OutboundExportData, out: java.io.OutputStream) {
        when (format) {
            ExportFormat.XLSX -> XlsxExport.write(data, out)
            ExportFormat.DOCX -> DocxExport.write(data, out)
            ExportFormat.PPTX -> PptxExport.write(data, out)
            ExportFormat.PDF -> PdfExport.write(data, out)
        }
    }
}
