package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.util.Formats
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.Locale

/** Penulis PDF minimal (PDF 1.4, teks Helvetica standar) — tanpa dependency Android, jalan di JVM & Robolectric. */
object PdfExport {
    private const val PAGE_W = 595f
    private const val PAGE_H = 842f
    private const val MARGIN_L = 34f
    private const val MARGIN_R = 34f
    private const val CONTENT_W = PAGE_W - MARGIN_L - MARGIN_R
    private const val HEAD_H = 20f
    private const val ROW_H = 16.5f
    private const val BOTTOM_LIMIT = PAGE_H - 44f

    fun write(data: OutboundExportData, out: OutputStream) {
        val canvas = Canvas()
        var y = drawTitle(canvas, data)

        val rekapHeader = listOf("NO", "SKU ID", "NAMA PRODUK", "TOTAL QTY", "JUMLAH TRANSAKSI")
        val rekapWidths = listOf(24f, 96f, 250f, 54f, 103f)
        val rekapAlign = listOf("center", "left", "left", "center", "center")
        val rekapRows = data.rows.mapIndexed { i, r ->
            listOf((i + 1).toString(), r.skuId, r.namaProduk, r.totalQty.toString(), r.jumlahTransaksi.toString())
        }
        y = drawSection(canvas, data, y, "REKAP PER SKU", rekapHeader, rekapWidths, rekapRows, rekapAlign)

        val logHeader = listOf("NO", "WAKTU", "SKU ID", "NAMA PRODUK", "QTY", "MODE", "LOOKUP")
        val logWidths = listOf(24f, 46f, 96f, 205f, 34f, 50f, 72f)
        val logAlign = listOf("center", "left", "left", "left", "center", "center", "center")
        val logRows = data.logs.mapIndexed { i, l ->
            val mode = when (l.inputMode) {
                OutboundLogEntity.MODE_MULTIPLIER -> "DUS" + (if (!l.multiplierDetail.isNullOrBlank()) " ${l.multiplierDetail}" else "")
                OutboundLogEntity.MODE_MANUAL -> "MANUAL"
                else -> "SCAN"
            }
            listOf(
                (i + 1).toString(),
                Formats.timeHms(l.timestamp),
                l.skuId,
                l.namaProduk ?: "-",
                l.qty.toString(),
                mode,
                l.lookupStatus
            )
        }
        canvas.newPage()
        drawContinuation(canvas, data)
        drawSection(canvas, data, 66f, "LOG DETAIL", logHeader, logWidths, logRows, logAlign)

        val total = canvas.pages.size
        canvas.pages.forEachIndexed { idx, page ->
            page.add(Cmd.Text(MARGIN_L, PAGE_H - 26f, 8f, false, 0x94A3B8, "SOA Scanner · Transfer Order"))
            val label = "Halaman ${idx + 1} / $total"
            page.add(Cmd.Text(PAGE_W - MARGIN_R - textWidth(label, 8f, false), PAGE_H - 26f, 8f, false, 0x94A3B8, label))
        }
        out.write(PdfBuilder(canvas.pages).build())
        out.flush()
    }

    private fun drawTitle(canvas: Canvas, data: OutboundExportData): Float {
        canvas.page.add(Cmd.Text(MARGIN_L, 56f, 15f, true, 0x0F172A, "REKAP TRANSFER ORDER"))
        canvas.page.add(Cmd.Text(MARGIN_L, 76f, 11f, true, 0x1D4ED8, clip(data.judul, 90)))
        val meta = "Dibuat: ${Formats.dateTime(data.tanggal)} · ${data.uniqueSku} SKU unik · ${data.totalQty} pcs · ${data.logs.size} transaksi"
        canvas.page.add(Cmd.Text(MARGIN_L, 91f, 8.5f, false, 0x64748B, meta))
        canvas.page.add(Cmd.Line(MARGIN_L, 100f, PAGE_W - MARGIN_R, 100f, 0x1D4ED8, 1.2f))
        return 112f
    }

    private fun drawContinuation(canvas: Canvas, data: OutboundExportData) {
        canvas.page.add(Cmd.Text(MARGIN_L, 46f, 8f, true, 0x64748B, clip("REKAP TRANSFER ORDER · ${data.judul}", 110)))
        canvas.page.add(Cmd.Line(MARGIN_L, 53f, PAGE_W - MARGIN_R, 53f, 0xE2E8F0, 0.8f))
    }

    private fun drawSection(
        canvas: Canvas,
        data: OutboundExportData,
        startY: Float,
        title: String,
        header: List<String>,
        widths: List<Float>,
        rows: List<List<String>>,
        aligns: List<String>
    ): Float {
        var y = startY

        fun newPageWithHeader() {
            canvas.newPage()
            drawContinuation(canvas, data)
            y = 66f
            canvas.page.add(Cmd.Text(MARGIN_L, y + 10f, 10f, true, 0x0F172A, title))
            y += 18f
            drawColumnHeader(canvas, y, header, widths, aligns)
            y += HEAD_H
        }

        if (y + 18f + HEAD_H + ROW_H > BOTTOM_LIMIT) {
            newPageWithHeader()
        } else {
            canvas.page.add(Cmd.Text(MARGIN_L, y + 10f, 10f, true, 0x0F172A, title))
            y += 18f
            drawColumnHeader(canvas, y, header, widths, aligns)
            y += HEAD_H
        }

        rows.forEachIndexed { idx, row ->
            if (y + ROW_H > BOTTOM_LIMIT) newPageWithHeader()
            if (idx % 2 == 1) canvas.page.add(Cmd.Rect(MARGIN_L, y, CONTENT_W, ROW_H, 0xF3F5F9))
            var x = MARGIN_L
            row.forEachIndexed { i, cell ->
                val text = fit(cell, widths[i] - 8f, 8f)
                val tx = if (aligns[i] == "center") x + (widths[i] - textWidth(text, 8f, false)) / 2f else x + 4f
                canvas.page.add(Cmd.Text(tx, y + 11.5f, 8f, false, 0x0F172A, text))
                x += widths[i]
            }
            canvas.page.add(Cmd.Line(MARGIN_L, y + ROW_H, PAGE_W - MARGIN_R, y + ROW_H, 0xE2E8F0, 0.5f))
            y += ROW_H
        }
        return y
    }

    private fun drawColumnHeader(canvas: Canvas, y: Float, header: List<String>, widths: List<Float>, aligns: List<String>) {
        canvas.page.add(Cmd.Rect(MARGIN_L, y, CONTENT_W, HEAD_H, 0x1D4ED8))
        var x = MARGIN_L
        header.forEachIndexed { i, text ->
            val w = textWidth(text, 8f, true)
            val tx = if (aligns[i] == "center") x + (widths[i] - w) / 2f else x + 4f
            canvas.page.add(Cmd.Text(tx, y + 13.2f, 8f, true, 0xFFFFFF, text))
            x += widths[i]
        }
    }

    private fun textWidth(text: String, size: Float, bold: Boolean): Float {
        val factor = if (bold) 0.55f else 0.50f
        return text.length * size * factor
    }

    private fun fit(text: String, width: Float, size: Float): String {
        val clean = text.replace("\n", " ").trim()
        val maxChars = (width / (size * 0.50f)).toInt().coerceAtLeast(4)
        return if (clean.length <= maxChars) clean else clean.take(maxChars - 2) + ".."
    }

    private class Canvas {
        val pages = mutableListOf<MutableList<Cmd>>()
        var page: MutableList<Cmd> = mutableListOf<Cmd>().also { pages.add(it) }

        fun newPage() {
            page = mutableListOf()
            pages.add(page)
        }
    }

    private sealed interface Cmd {
        data class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val color: Int) : Cmd
        data class Text(val x: Float, val baseline: Float, val size: Float, val bold: Boolean, val color: Int, val text: String) : Cmd
        data class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val color: Int, val width: Float) : Cmd
    }

    private class PdfBuilder(private val pages: List<List<Cmd>>) {
        fun build(): ByteArray {
            val out = ByteArrayOutputStream()
            val offsets = HashMap<Int, Int>()

            fun write(s: String) {
                out.write(s.toByteArray(Charsets.ISO_8859_1))
            }

            fun beginObj(id: Int) {
                offsets[id] = out.size()
                write("$id 0 obj\n")
            }

            fun endObj() {
                write("endobj\n")
            }

            write("%PDF-1.4\n")
            out.write(byteArrayOf(0x25, 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), 0x0A))

            val pageCount = pages.size
            val pageIds = IntArray(pageCount) { 5 + it * 2 }

            beginObj(1)
            write("<< /Type /Catalog /Pages 2 0 R >>\n")
            endObj()

            beginObj(2)
            write("<< /Type /Pages /Count $pageCount /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] >>\n")
            endObj()

            beginObj(3)
            write("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\n")
            endObj()

            beginObj(4)
            write("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\n")
            endObj()

            pages.forEachIndexed { i, cmds ->
                val contentId = 6 + i * 2
                beginObj(pageIds[i])
                write(
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${fmt(PAGE_W)} ${fmt(PAGE_H)}] " +
                        "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentId 0 R >>\n"
                )
                endObj()

                val bytes = renderContent(cmds).toByteArray(Charsets.ISO_8859_1)
                beginObj(contentId)
                write("<< /Length ${bytes.size} >>\nstream\n")
                out.write(bytes)
                write("\nendstream\n")
                endObj()
            }

            val maxId = 4 + pageCount * 2
            val xrefPos = out.size()
            write("xref\n0 ${maxId + 1}\n")
            write("0000000000 65535 f \n")
            for (id in 1..maxId) {
                write(String.format(Locale.US, "%010d 00000 n \n", offsets[id] ?: 0))
            }
            write("trailer\n<< /Size ${maxId + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
            return out.toByteArray()
        }

        private fun renderContent(cmds: List<Cmd>): String {
            val sb = StringBuilder()
            for (cmd in cmds) {
                when (cmd) {
                    is Cmd.Rect -> {
                        val (r, g, b) = rgb(cmd.color)
                        sb.append("$r $g $b rg ${fmt(cmd.x)} ${fmt(PAGE_H - cmd.y - cmd.h)} ${fmt(cmd.w)} ${fmt(cmd.h)} re f\n")
                    }
                    is Cmd.Line -> {
                        val (r, g, b) = rgb(cmd.color)
                        sb.append("$r $g $b RG ${fmt(cmd.width)} w ${fmt(cmd.x1)} ${fmt(PAGE_H - cmd.y1)} m ${fmt(cmd.x2)} ${fmt(PAGE_H - cmd.y2)} l S\n")
                    }
                    is Cmd.Text -> {
                        val (r, g, b) = rgb(cmd.color)
                        val font = if (cmd.bold) "F2" else "F1"
                        sb.append("$r $g $b rg BT /$font ${fmt(cmd.size)} Tf 1 0 0 1 ${fmt(cmd.x)} ${fmt(PAGE_H - cmd.baseline)} Tm (${pdfText(cmd.text)}) Tj ET\n")
                    }
                }
            }
            return sb.toString()
        }
    }

    private fun rgb(color: Int): Triple<String, String, String> {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        return Triple(fmt3(r), fmt3(g), fmt3(b))
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
    private fun fmt3(v: Float): String = String.format(Locale.US, "%.3f", v)

    private fun pdfText(value: String): String = buildString {
        for (ch in value) {
            when {
                ch == '\\' -> append("\\\\")
                ch == '(' -> append("\\(")
                ch == ')' -> append("\\)")
                ch.code in 32..126 -> append(ch)
                ch == '—' || ch == '–' || ch == '·' -> append('-')
                ch == '’' -> append('\'')
                ch == '“' || ch == '”' -> append('"')
                ch == '…' -> append("...")
                else -> append('?')
            }
        }
    }
}
