package com.agentsdeck.soascanner.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EdpParserTest {

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            for ((name, content) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return bos.toByteArray()
    }

    @Test
    fun csv_supports_quotes_semicolon_and_leading_zero() {
        val csv = "No;Kode Barang;Nama Produk;Qty\r\n" +
            "1;0012345;\"PAPER ONE, FC 75 GR A4\";20\r\n" +
            "2;0099112;\"BUKU \"\"SIDU\"\" 38 LBR\";24\r\n"
        val grid = EdpParser.parseCsv(csv)
        assertEquals(3, grid.size)
        assertEquals(listOf("No", "Kode Barang", "Nama Produk", "Qty"), grid[0])
        assertEquals("0012345", grid[1][1])
        assertEquals("PAPER ONE, FC 75 GR A4", grid[1][2])
        assertEquals("BUKU \"SIDU\" 38 LBR", grid[2][2])
    }

    @Test
    fun csv_parses_utf8_bom_and_empty_trailing_line() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "ID,NAMA,QTY\n001,ROTAN,5\n".toByteArray(Charsets.UTF_8)
        val grid = EdpParser.parseCsv(EdpParser.decodeText(bytes))
        assertEquals(2, grid.size)
        assertEquals("001", grid[1][0])
    }

    @Test
    fun xlsx_reads_shared_strings_numbers_and_inline_strings() {
        val workbook = """<?xml version="1.0" encoding="UTF-8"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets>
            </workbook>"""
        val rels = """<?xml version="1.0" encoding="UTF-8"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            </Relationships>"""
        val shared = """<?xml version="1.0" encoding="UTF-8"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="5" uniqueCount="5">
              <si><t>No</t></si>
              <si><t>Kode Barang</t></si>
              <si><t>Nama Produk</t></si>
              <si><t>Qty</t></si>
              <si><t>0012345</t></si>
            </sst>"""
        val sheet = """<?xml version="1.0" encoding="UTF-8"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="B1" t="s"><v>1</v></c>
                  <c r="C1" t="s"><v>2</v></c>
                  <c r="D1" t="s"><v>3</v></c>
                </row>
                <row r="2">
                  <c r="A2"><v>1</v></c>
                  <c r="B2" t="s"><v>4</v></c>
                  <c r="C2" t="inlineStr"><is><t>PAPER ONE FC 75 GR A4</t></is></c>
                  <c r="D2"><v>20.0</v></c>
                </row>
                <row r="3">
                  <c r="A3"><v>2</v></c>
                  <c r="B3"><v>12345</v></c>
                  <c r="C3" t="s"><v>2</v></c>
                  <c r="D3"><v>5</v></c>
                </row>
              </sheetData>
            </worksheet>"""
        val bytes = zip(
            "xl/workbook.xml" to workbook,
            "xl/_rels/workbook.xml.rels" to rels,
            "xl/sharedStrings.xml" to shared,
            "xl/worksheets/sheet1.xml" to sheet
        )
        val grid = EdpParser.parseXlsx(bytes)
        assertEquals(3, grid.size)
        assertEquals(listOf("No", "Kode Barang", "Nama Produk", "Qty"), grid[0].take(4))
        assertEquals("1", grid[1][0])
        assertEquals("0012345", grid[1][1])
        assertEquals("PAPER ONE FC 75 GR A4", grid[1][2])
        assertEquals("20.0", grid[1][3])
        assertEquals("12345", grid[2][1])
    }

    @Test
    fun docx_reads_first_table_only() {
        val doc = """<?xml version="1.0" encoding="UTF-8"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Judul dokumen</w:t></w:r></w:p>
                <w:tbl>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>No</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>Kode Barang</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>Nama Produk</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>Qty</w:t></w:r></w:p></w:tc>
                  </w:tr>
                  <w:tr>
                    <w:tc><w:p><w:r><w:t>1</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>0012345</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>PAPER ONE FC 75 GR A4</w:t></w:r></w:p></w:tc>
                    <w:tc><w:p><w:r><w:t>20</w:t></w:r></w:p></w:tc>
                  </w:tr>
                </w:tbl>
                <w:tbl><w:tr><w:tc><w:p><w:r><w:t>tabel kedua</w:t></w:r></w:p></w:tc></w:tr></w:tbl>
              </w:body>
            </w:document>"""
        val bytes = zip("word/document.xml" to doc)
        val grid = EdpParser.parseDocx(bytes)
        assertEquals(2, grid.size)
        assertEquals("0012345", grid[1][1])
        assertEquals(4, grid[1].size)
    }

    @Test(expected = EdpParseException::class)
    fun unsupported_extension_is_rejected() {
        EdpParser.parse("data.pdf", "x".byteInputStream())
    }

    @Test
    fun analyze_sheet_builds_items_and_skips_footer() {
        val grid = listOf(
            listOf("DAFTAR MUTASI", "", "", ""),
            listOf("No", "Kode Barang", "Nama Produk", "Qty"),
            listOf("1", "0012345", "PAPER ONE FC 75 GR A4", "20"),
            listOf("2", "12345.0", "BUKU TULIS SIDU 38 LBR", "24.0"),
            listOf("", "", "", ""),
            listOf("3", "", "TANPA ID", "5"),
            listOf("4", "0099112", "PULPEN STANDARD AE7", "12 pcs"),
            listOf("TOTAL", "", "", "56")
        )
        val sheet = EdpAnalyzer.buildSheet(grid)
        assertTrue(sheet.headerDetected)
        assertEquals(1, sheet.headerRowIndex)
        val mapping = EdpAnalyzer.detect(sheet.headers)
        assertEquals(0, mapping.noUrutCol)
        assertEquals(1, mapping.idCol)
        assertEquals(2, mapping.namaCol)
        assertEquals(3, mapping.qtyCol)
        val result = EdpAnalyzer.buildItems(sheet, mapping)
        assertEquals(3, result.items.size)
        assertEquals("0012345", result.items[0].skuId)
        assertEquals(20, result.items[0].targetQty)
        assertEquals("12345", result.items[1].skuId)
        assertEquals(24, result.items[1].targetQty)
        assertEquals("0099112", result.items[2].skuId)
        assertEquals(12, result.items[2].targetQty)
        assertEquals(4, result.items[2].noUrut)
        assertTrue(result.skipped >= 2)
    }

    @Test
    fun header_less_sheet_generates_numbers_and_requires_mapping() {
        val sheet = EdpAnalyzer.buildSheet(listOf(
            listOf("0012345", "PAPER ONE", "20"),
            listOf("0012388", "PAPER ONE 80", "10")
        ))
        assertTrue(!sheet.headerDetected)
        assertEquals(-1, sheet.headerRowIndex)
        assertEquals(listOf("Kolom A", "Kolom B", "Kolom C"), sheet.headers)
        val mapping = EdpMapping(noUrutCol = null, idCol = 0, namaCol = 1, qtyCol = 2)
        val result = EdpAnalyzer.buildItems(sheet, mapping)
        assertEquals(listOf(1, 2), result.items.map { it.noUrut })
    }

    @Test
    fun normalize_sku_keeps_leading_zero_and_strips_excel_decimal() {
        assertEquals("0012345", EdpAnalyzer.normalizeSku(" 0012345 "))
        assertEquals("12345", EdpAnalyzer.normalizeSku("12345.0"))
        assertEquals("0012345", EdpAnalyzer.normalizeSku("0012345.00"))
        assertEquals("007", EdpAnalyzer.normalizeSku("'007"))
        assertEquals("ABC-01", EdpAnalyzer.normalizeSku(" ABC-01 "))
        assertEquals("91234000", EdpAnalyzer.normalizeSku("9.1234E7"))
    }

    @Test
    fun parse_qty_handles_formats() {
        assertEquals(20, EdpAnalyzer.parseQty("20"))
        assertEquals(20, EdpAnalyzer.parseQty("20.0"))
        assertEquals(1000, EdpAnalyzer.parseQty("1.000"))
        assertEquals(12, EdpAnalyzer.parseQty("12 pcs"))
        assertEquals(2, EdpAnalyzer.parseQty("1,5"))
        assertEquals(null, EdpAnalyzer.parseQty("0"))
        assertEquals(null, EdpAnalyzer.parseQty("-0"))
        assertEquals(null, EdpAnalyzer.parseQty("abc"))
        assertEquals(null, EdpAnalyzer.parseQty(""))
        // EDP tidak mungkin minus: nilai negatif dibaca positif.
        assertEquals(3, EdpAnalyzer.parseQty("-3"))
        assertEquals(1, EdpAnalyzer.parseQty("-1"))
        assertEquals(1, EdpAnalyzer.parseQty(" -1 "))
        assertEquals(20, EdpAnalyzer.parseQty("-20.0"))
        assertEquals(24, EdpAnalyzer.parseQty("-24 pcs"))
    }

    @Test
    fun negative_qty_rows_are_imported_as_positive() {
        val sheet = EdpAnalyzer.buildSheet(listOf(
            listOf("No", "Kode", "Nama Produk", "Qty"),
            listOf("1", "208405222", "SEULGI FLOWER POT 13H ROSE ORANGE ST", "-1"),
            listOf("2", "9906499", "KUKIKO MINI PLUSH FUZZY FRIEND B30815-15", "-12")
        ))
        val mapping = EdpAnalyzer.detect(sheet.headers)
        assertEquals(3, mapping.qtyCol)
        val result = EdpAnalyzer.buildItems(sheet, mapping)
        assertEquals(2, result.items.size)
        assertEquals(1, result.items[0].targetQty)
        assertEquals(12, result.items[1].targetQty)
        assertEquals(0, result.skipped)
        // preview juga menampilkan qty positif
        val preview = EdpAnalyzer.preview(sheet, mapping)
        assertEquals("1", preview[0].qty)
    }

    @Test
    fun preview_returns_at_most_five_rows_with_normalized_id() {
        val rows = ArrayList<List<String>>()
        rows.add(listOf("No", "ID", "Nama Produk", "Qty"))
        for (i in 1..8) rows.add(listOf(i.toString(), "00$i", "Produk $i", i.toString()))
        val sheet = EdpAnalyzer.buildSheet(rows)
        val mapping = EdpAnalyzer.detect(sheet.headers)
        val preview = EdpAnalyzer.preview(sheet, mapping)
        assertEquals(5, preview.size)
        assertEquals("001", preview[0].sku)
        assertEquals("Produk 1", preview[0].nama)
    }

    @Test
    fun detects_alternate_headers() {
        val m = EdpAnalyzer.detect(listOf("NO.", "ID BARANG", "DESKRIPSI", "QUANTITY"))
        assertEquals(0, m.noUrutCol)
        assertEquals(1, m.idCol)
        assertEquals(2, m.namaCol)
        assertEquals(3, m.qtyCol)
        val m2 = EdpAnalyzer.detect(listOf("Kode", "Nama Barang", "Jumlah", "Baris"))
        assertEquals(0, m2.idCol)
        assertEquals(1, m2.namaCol)
        assertEquals(2, m2.qtyCol)
        assertEquals(3, m2.noUrutCol)
    }
}
