package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.data.OutboundPivotRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class OutboundExportTest {
    private fun sample(rows: Int = 30, logs: Int = 60): OutboundExportData {
        val pivot = (1..rows).map { i ->
            OutboundPivotRow(
                skuId = (1000000 + i).toString(),
                namaProduk = if (i % 7 == 0) "-" else "PRODUK UJI $i — EDISI <KHUSUS> & COVER",
                totalQty = i,
                jumlahTransaksi = (i % 5) + 1
            )
        }
        val logList = (1..logs).map { i ->
            OutboundLogEntity(
                id = i.toLong(),
                sessionId = 1,
                skuId = (1000000 + (i % rows) + 1).toString(),
                namaProduk = if (i % 9 == 0) null else "PRODUK UJI ${(i % rows) + 1}",
                lookupStatus = when (i % 4) {
                    0 -> OutboundLogEntity.LOOKUP_FALLBACK
                    1 -> OutboundLogEntity.LOOKUP_API_OK
                    2 -> OutboundLogEntity.LOOKUP_CACHED
                    else -> OutboundLogEntity.LOOKUP_OFF
                },
                qty = (i % 3) + 1,
                inputMode = when (i % 3) {
                    0 -> OutboundLogEntity.MODE_SCAN
                    1 -> OutboundLogEntity.MODE_MANUAL
                    else -> OutboundLogEntity.MODE_MULTIPLIER
                },
                multiplierDetail = if (i % 3 == 2) "2x3" else null,
                timestamp = 1766700000000L + i * 1000L
            )
        }
        return OutboundExportData(
            judul = "Transfer Order 25 Des 2026, 13:05",
            tanggal = 1766700000000L,
            rows = pivot,
            logs = logList
        )
    }

    private fun write(format: ExportFormat, data: OutboundExportData): ByteArray {
        val out = ByteArrayOutputStream()
        ExportWriter.write(format, data, out)
        val bytes = out.toByteArray()
        // simpan sampel ke build/tmp untuk validasi eksternal (openpyxl/python-docx/python-pptx/pypdf)
        val dir = File("build/tmp/outbound-export-samples").apply { mkdirs() }
        File(dir, "sample.${format.ext}").writeBytes(bytes)
        return bytes
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                map[entry.name] = zip.readBytes()
            }
        }
        return map
    }

    private fun parseXml(bytes: ByteArray): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(InputSource(StringReader(String(bytes, Charsets.UTF_8)))).documentElement
    }

    private fun countElements(bytes: ByteArray, tag: String): Int {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(String(bytes, Charsets.UTF_8))))
        return doc.getElementsByTagNameNS("*", tag).length
    }

    @Test
    fun xlsx_has_only_rekap_sheet_without_log_detail() {
        val data = sample()
        val bytes = write(ExportFormat.XLSX, data)
        val entries = unzip(bytes)
        listOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml")
            .forEach { assertTrue("missing $it", entries.containsKey(it)) }
        assertFalse("sheet Log Detail harus sudah dihapus", entries.containsKey("xl/worksheets/sheet2.xml"))
        entries.values.forEach { parseXml(it) }
        val sheet1 = String(entries["xl/worksheets/sheet1.xml"]!!, Charsets.UTF_8)
        assertTrue(sheet1.contains("TOTAL QTY"))
        assertFalse("kolom JUMLAH TRANSAKSI harus sudah dihapus", sheet1.contains("JUMLAH TRANSAKSI"))
        assertFalse("isi Log Detail tidak boleh ada di Excel", sheet1.contains("MULTIPLIER"))
        assertTrue(sheet1.contains("PRODUK UJI 1 — EDISI &lt;KHUSUS&gt; &amp; COVER"))
        assertEquals(data.rows.size + 1, Regex("<row ").findAll(sheet1).count())
        val workbook = String(entries["xl/workbook.xml"]!!, Charsets.UTF_8)
        assertTrue(workbook.contains("name=\"Rekap\""))
        assertFalse(workbook.contains("Log Detail"))
        assertFalse(String(entries["xl/_rels/workbook.xml.rels"]!!, Charsets.UTF_8).contains("sheet2.xml"))
    }

    @Test
    fun docx_has_rekap_and_log_tables_with_valid_xml() {
        val data = sample()
        val bytes = write(ExportFormat.DOCX, data)
        val entries = unzip(bytes)
        listOf("[Content_Types].xml", "_rels/.rels", "word/document.xml", "word/styles.xml", "word/_rels/document.xml.rels")
            .forEach { assertTrue("missing $it", entries.containsKey(it)) }
        entries.values.forEach { parseXml(it) }
        val doc = String(entries["word/document.xml"]!!, Charsets.UTF_8)
        assertTrue(doc.contains("REKAP TRANSFER ORDER"))
        assertTrue(doc.contains("REKAP PER SKU"))
        assertTrue(doc.contains("LOG DETAIL"))
        assertFalse("kolom JUMLAH TRANSAKSI harus sudah dihapus", doc.contains("JUMLAH TRANSAKSI"))
        assertTrue(doc.contains("w:type=\"page\""))
        assertTrue(doc.contains("w:tblHeader"))
        // 2 tabel: rekap (header + rows) + log (header + logs)
        assertEquals(data.rows.size + data.logs.size + 2, Regex("<w:tr>").findAll(doc).count())
    }

    @Test
    fun pptx_paginates_rows_and_every_slide_is_valid() {
        val data = sample()
        val bytes = write(ExportFormat.PPTX, data)
        val entries = unzip(bytes)
        val slideEntries = entries.keys.filter { Regex("ppt/slides/slide\\d+\\.xml").matches(it) }
        assertEquals(1 + (data.rows.size + 12) / 13, slideEntries.size)
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.values.forEach { parseXml(it) }
        val pres = String(entries["ppt/presentation.xml"]!!, Charsets.UTF_8)
        assertEquals(slideEntries.size, Regex("<p:sldId ").findAll(pres).count())
        val ct = String(entries["[Content_Types].xml"]!!, Charsets.UTF_8)
        assertEquals(slideEntries.size, Regex("ppt/slides/slide\\d+\\.xml").findAll(ct).count())
        val slide2 = String(entries["ppt/slides/slide2.xml"]!!, Charsets.UTF_8)
        assertTrue(slide2.contains("Rekap per SKU (1/3)"))
        assertTrue(slide2.contains("Halaman 2 / 4"))
        assertFalse("kolom JUMLAH TRANSAKSI harus sudah dihapus", slide2.contains("JUMLAH TRANSAKSI"))
        // 4 kolom per baris tabel rekap: NO, SKU ID, NAMA PRODUK, TOTAL QTY
        assertEquals(4, Regex("<a:gridCol ").findAll(slide2).count())
        assertEquals(4, Regex("<a:tc>").findAll(slide2).count() / (Regex("<a:tr ").findAll(slide2).count()))
        val slide4 = String(entries["ppt/slides/slide4.xml"]!!, Charsets.UTF_8)
        assertTrue(slide4.contains("Rekap per SKU (3/3)"))
        assertTrue(slide4.contains("Halaman 4 / 4"))
        // total <a:tr> di slide tabel = header per slide + semua baris data
        assertEquals(3 + data.rows.size, (2..4).sumOf { idx ->
            Regex("<a:tr ").findAll(String(entries["ppt/slides/slide$idx.xml"]!!, Charsets.UTF_8)).count()
        })
    }

    @Test
    fun pdf_is_wellformed_and_has_repeated_headers_and_page_numbers() {
        val data = sample()
        val bytes = write(ExportFormat.PDF, data)
        val text = String(bytes, Charsets.ISO_8859_1)
        assertTrue(text.startsWith("%PDF-1.4"))
        assertTrue(text.trimEnd().endsWith("%%EOF"))
        assertTrue(text.contains("/Count 3"))
        assertEquals(3, Regex("/Type /Page ").findAll(text).count())
        assertTrue(text.contains("REKAP TRANSFER ORDER"))
        assertFalse("kolom JUMLAH TRANSAKSI harus sudah dihapus", text.contains("JUMLAH TRANSAKSI"))
        assertTrue(text.contains("Halaman 1 / 3"))
        assertTrue(text.contains("Halaman 2 / 3"))
        assertTrue(text.contains("Halaman 3 / 3"))
        // header tabel "REKAP PER SKU" muncul tiap halaman rekap, "LOG DETAIL" tiap halaman log
        assertTrue(text.contains("(REKAP PER SKU) Tj"))
        assertTrue(Regex("\\(LOG DETAIL\\) Tj").findAll(text).count() >= 2)
        assertTrue(Regex("\\(NO\\) Tj").findAll(text).count() >= 3)
        assertTrue(text.contains("startxref"))
    }

    @Test
    fun file_names_are_sanitized_and_have_extension() {
        val now = 1766700000000L
        val base = ExportNames.fileBase("Transfer Order 25 Des", now)
        assertTrue("unexpected: $base", base.matches(Regex("^rekap_transfer_order_25_des_\\d{8}_\\d{4}$")))
        val weird = ExportNames.fileBase("Transfer Order — Store 10372!", now)
        assertTrue(Regex("^[a-z0-9_]+$").matches(weird))
        ExportFormat.entries.forEach { f ->
            val name = ExportNames.fileName("Transfer Order", f, now)
            assertTrue(name.endsWith("." + f.ext))
            assertFalse(name.contains(" "))
        }
        assertTrue(ExportNames.fileBase("!!!", now).startsWith("rekap_transfer_order_"))
    }

    @Test
    fun shared_and_saved_file_name_uses_session_name_and_is_sanitized() {
        // default: nama file = nama sesi (bisa diedit user di sheet Export)
        assertEquals("Transfer Order 25 Des 2026, 10.00.xlsx", ExportNames.fileNameFor("Transfer Order 25 Des 2026, 10:00", ExportFormat.XLSX))
        assertEquals("Rekap Toko A.pdf", ExportNames.fileNameFor("  Rekap  Toko/A  ", ExportFormat.PDF))
        assertEquals("a b.c d.pptx", ExportNames.fileNameFor("a\\b:c?d", ExportFormat.PPTX))
        assertEquals("Transfer Order.docx", ExportNames.fileNameFor("   ", ExportFormat.DOCX))
        // tidak lagi memakai stamp timestamp di belakang
        assertFalse(ExportNames.fileNameFor("Transfer Order 25 Des", ExportFormat.XLSX).contains("rekap_"))
    }
}
