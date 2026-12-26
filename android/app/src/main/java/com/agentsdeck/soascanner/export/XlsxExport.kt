package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.util.Formats
import java.io.OutputStream

/** Penulis .xlsx minimal (OOXML murni, tanpa library): sheet "Rekap" + "Log Detail". */
object XlsxExport {
    fun write(data: OutboundExportData, out: OutputStream) {
        val rekapHeader = listOf("NO", "SKU ID", "NAMA PRODUK", "TOTAL QTY", "JUMLAH TRANSAKSI")
        val rekapRows = data.rows.mapIndexed { i, r ->
            listOf((i + 1).toString(), r.skuId, r.namaProduk, r.totalQty.toString(), r.jumlahTransaksi.toString())
        }
        val logHeader = listOf("NO", "WAKTU", "SKU ID", "NAMA PRODUK", "QTY", "MODE", "MULTIPLIER", "LOOKUP STATUS")
        val logRows = data.logs.mapIndexed { i, l ->
            listOf(
                (i + 1).toString(),
                Formats.dateTime(l.timestamp),
                l.skuId,
                l.namaProduk ?: "-",
                l.qty.toString(),
                l.inputMode,
                l.multiplierDetail ?: "",
                l.lookupStatus
            )
        }

        val sheet1 = sheetXml(
            header = rekapHeader,
            rows = rekapRows,
            widths = listOf(6, 18, 62, 12, 20),
            numericCols = setOf(0, 3, 4),
            centerCols = setOf(0, 3, 4)
        )
        val sheet2 = sheetXml(
            header = logHeader,
            rows = logRows,
            widths = listOf(6, 22, 18, 58, 8, 14, 12, 16),
            numericCols = setOf(0, 4),
            centerCols = setOf(0, 4)
        )

        writeZip(
            out,
            listOf(
                "[Content_Types].xml" to CONTENT_TYPES,
                "_rels/.rels" to ROOT_RELS,
                "xl/workbook.xml" to WORKBOOK,
                "xl/_rels/workbook.xml.rels" to WORKBOOK_RELS,
                "xl/styles.xml" to STYLES,
                "xl/worksheets/sheet1.xml" to sheet1,
                "xl/worksheets/sheet2.xml" to sheet2
            )
        )
    }

    private fun colName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (true) {
            sb.insert(0, ('A' + (n % 26)))
            n = n / 26 - 1
            if (n < 0) break
        }
        return sb.toString()
    }

    private fun sheetXml(
        header: List<String>,
        rows: List<List<String>>,
        widths: List<Int>,
        numericCols: Set<Int>,
        centerCols: Set<Int>
    ): String {
        val lastCol = colName(header.size - 1)
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<dimension ref="A1:$lastCol${rows.size + 1}"/>""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/><selection pane="bottomLeft" activeCell="A2" sqref="A2"/></sheetView></sheetViews>""")
        sb.append("""<sheetFormatPr defaultRowHeight="15"/>""")
        sb.append("<cols>")
        widths.forEachIndexed { i, w -> sb.append("""<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""") }
        sb.append("</cols><sheetData>")
        sb.append("""<row r="1" ht="24" customHeight="1">""")
        header.forEachIndexed { c, text ->
            sb.append("""<c r="${colName(c)}1" s="1" t="inlineStr"><is><t xml:space="preserve">${Xml.esc(text)}</t></is></c>""")
        }
        sb.append("</row>")
        rows.forEachIndexed { rIdx, row ->
            val r = rIdx + 2
            sb.append("""<row r="$r">""")
            row.forEachIndexed { c, value ->
                val ref = "${colName(c)}$r"
                val style = if (c in centerCols) 3 else 2
                val num = value.trim().toLongOrNull()
                if (c in numericCols && num != null) {
                    sb.append("""<c r="$ref" s="$style"><v>$num</v></c>""")
                } else {
                    sb.append("""<c r="$ref" s="$style" t="inlineStr"><is><t xml:space="preserve">${Xml.esc(value)}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private val WORKBOOK = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="Rekap" sheetId="1" r:id="rId1"/><sheet name="Log Detail" sheetId="2" r:id="rId2"/></sheets>
</workbook>"""

    private val WORKBOOK_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
<Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<fonts count="2">
<font><sz val="11"/><name val="Calibri"/><family val="2"/></font>
<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/><family val="2"/></font>
</fonts>
<fills count="3">
<fill><patternFill patternType="none"/></fill>
<fill><patternFill patternType="gray125"/></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/><bgColor indexed="64"/></patternFill></fill>
</fills>
<borders count="2">
<border><left/><right/><top/><bottom/><diagonal/></border>
<border><left style="thin"><color rgb="FFCBD5E1"/></left><right style="thin"><color rgb="FFCBD5E1"/></right><top style="thin"><color rgb="FFCBD5E1"/></top><bottom style="thin"><color rgb="FFCBD5E1"/></bottom><diagonal/></border>
</borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="4">
<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="top"/></xf>
</cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""
}
