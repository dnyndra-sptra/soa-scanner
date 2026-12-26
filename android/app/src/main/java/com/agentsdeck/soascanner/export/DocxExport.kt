package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.util.Formats
import java.io.OutputStream

/** Penulis .docx minimal (WordprocessingML murni): judul, tabel rekap, halaman log detail. */
object DocxExport {
    fun write(data: OutboundExportData, out: OutputStream) {
        val rekapHeader = listOf("NO", "SKU ID", "NAMA PRODUK", "TOTAL QTY", "JUMLAH TRANSAKSI")
        val rekapWidths = listOf(600, 1900, 4438, 1100, 1600)
        val rekapRows = data.rows.mapIndexed { i, r ->
            listOf((i + 1).toString(), r.skuId, r.namaProduk, r.totalQty.toString(), r.jumlahTransaksi.toString())
        }
        val logHeader = listOf("NO", "WAKTU", "SKU ID", "NAMA PRODUK", "QTY", "MODE", "LOOKUP")
        val logWidths = listOf(500, 900, 1700, 3338, 700, 1100, 1400)
        val logRows = data.logs.mapIndexed { i, l ->
            listOf(
                (i + 1).toString(),
                Formats.dateTime(l.timestamp),
                l.skuId,
                l.namaProduk ?: "-",
                l.qty.toString(),
                l.inputMode + (if (!l.multiplierDetail.isNullOrBlank()) " ${l.multiplierDetail}" else ""),
                l.lookupStatus
            )
        }

        val body = StringBuilder()
        body.append(paragraph("REKAP TRANSFER ORDER", size = 30, bold = true, spaceAfter = 60))
        body.append(paragraph(data.judul, size = 24, bold = true, color = "1D4ED8", spaceAfter = 60))
        body.append(
            paragraph(
                "Dibuat: ${Formats.dateTime(data.tanggal)} · ${data.uniqueSku} SKU unik · ${data.totalQty} pcs · ${data.logs.size} transaksi",
                size = 18, color = "64748B", spaceAfter = 200
            )
        )
        body.append(paragraph("REKAP PER SKU", size = 22, bold = true, spaceAfter = 100))
        body.append(table(rekapHeader, rekapRows, rekapWidths, setOf(0, 3, 4)))
        body.append("""<w:p/>""")
        body.append(pageBreak())
        body.append(paragraph("LOG DETAIL", size = 22, bold = true, spaceAfter = 100))
        body.append(table(logHeader, logRows, logWidths, setOf(0, 4)))
        body.append("""<w:p/>""")
        body.append(
            """<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134" w:header="708" w:footer="708" w:gutter="0"/></w:sectPr>"""
        )

        val document = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><w:body>$body</w:body></w:document>"""

        writeZip(
            out,
            listOf(
                "[Content_Types].xml" to CONTENT_TYPES,
                "_rels/.rels" to ROOT_RELS,
                "word/document.xml" to document,
                "word/styles.xml" to STYLES,
                "word/_rels/document.xml.rels" to DOCUMENT_RELS
            )
        )
    }

    private fun paragraph(
        text: String,
        size: Int = 20,
        bold: Boolean = false,
        color: String? = null,
        spaceAfter: Int = 80
    ): String {
        val rPr = buildString {
            if (bold) append("<w:b/>")
            if (color != null) append("""<w:color w:val="$color"/>""")
            append("""<w:sz w:val="$size"/><w:szCs w:val="$size"/>""")
        }
        return """<w:p><w:pPr><w:spacing w:after="$spaceAfter"/></w:pPr><w:r><w:rPr>$rPr</w:rPr><w:t xml:space="preserve">${Xml.esc(text)}</w:t></w:r></w:p>"""
    }

    private fun pageBreak(): String = """<w:p><w:r><w:br w:type="page"/></w:r></w:p>"""

    private fun table(header: List<String>, rows: List<List<String>>, widths: List<Int>, centerCols: Set<Int>): String {
        val sb = StringBuilder()
        sb.append("""<w:tbl><w:tblPr><w:tblW w:w="${widths.sum()}" w:type="dxa"/><w:tblBorders>""")
        for (side in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
            sb.append("""<w:$side w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>""")
        }
        sb.append("""</w:tblBorders><w:tblCellMar><w:top w:w="40" w:type="dxa"/><w:left w:w="80" w:type="dxa"/><w:bottom w:w="40" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tblCellMar><w:tblLayout w:type="fixed"/></w:tblPr><w:tblGrid>""")
        widths.forEach { sb.append("""<w:gridCol w:w="$it"/>""") }
        sb.append("</w:tblGrid>")
        sb.append("<w:tr><w:trPr><w:tblHeader/></w:trPr>")
        header.forEachIndexed { i, text -> sb.append(cell(text, widths[i], header = true, center = i in centerCols)) }
        sb.append("</w:tr>")
        rows.forEach { row ->
            sb.append("<w:tr>")
            row.forEachIndexed { i, text -> sb.append(cell(text, widths[i], header = false, center = i in centerCols)) }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
        return sb.toString()
    }

    private fun cell(text: String, width: Int, header: Boolean, center: Boolean): String {
        val shd = if (header) """<w:shd w:val="clear" w:color="auto" w:fill="1D4ED8"/>""" else ""
        val jc = if (center) "center" else "left"
        val rPr = buildString {
            if (header) append("""<w:b/><w:color w:val="FFFFFF"/>""")
            append("""<w:sz w:val="16"/><w:szCs w:val="16"/>""")
        }
        return """<w:tc><w:tcPr><w:tcW w:w="$width" w:type="dxa"/>$shd</w:tcPr><w:p><w:pPr><w:spacing w:after="0"/><w:jc w:val="$jc"/></w:pPr><w:r><w:rPr>$rPr</w:rPr><w:t xml:space="preserve">${Xml.esc(text)}</w:t></w:r></w:p></w:tc>"""
    }

    private val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

    private val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private val DOCUMENT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:eastAsia="Calibri" w:cs="Calibri"/><w:sz w:val="20"/><w:szCs w:val="20"/></w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after="0"/></w:pPr></w:pPrDefault></w:docDefaults>
<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
</w:styles>"""
}
