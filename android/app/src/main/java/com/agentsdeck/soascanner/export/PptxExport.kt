package com.agentsdeck.soascanner.export

import com.agentsdeck.soascanner.util.Formats
import java.io.OutputStream

/** Penulis .pptx minimal (PresentationML murni): 1 slide judul + slide tabel dengan paginasi otomatis. */
object PptxExport {
    private const val SLIDE_W = 12192000L
    private const val SLIDE_H = 6858000L
    private const val MARGIN = 457200L
    private const val CONTENT_W = SLIDE_W - 2 * MARGIN
    private const val ROWS_PER_SLIDE = 13

    private val HEADER = listOf("NO", "SKU ID", "NAMA PRODUK", "TOTAL QTY", "JUMLAH TRANSAKSI")
    private val ALIGNS = listOf("ctr", "l", "l", "ctr", "ctr")
    private val WIDTHS = listOf(451104L, 1578864L, 6879336L, 1014984L, 1353312L) // total = CONTENT_W
    private val MAX_CHARS = listOf(4, 24, 78, 7, 8)

    fun write(data: OutboundExportData, out: OutputStream) {
        val slides = mutableListOf<String>()
        val chunks = data.rows.chunked(ROWS_PER_SLIDE).ifEmpty { listOf(emptyList()) }

        slides.add(titleSlide(data))
        chunks.forEachIndexed { idx, chunk ->
            slides.add(tableSlide(data, chunk, pageIndex = idx + 1, tablePages = chunks.size))
        }
        val totalSlides = slides.size
        val finalSlides = slides.mapIndexed { idx, xml ->
            xml.replace("@@PAGE@@", "Halaman ${idx + 1} / $totalSlides")
        }

        val entries = mutableListOf<Pair<String, String>>()
        entries.add("[Content_Types].xml" to contentTypes(totalSlides))
        entries.add("_rels/.rels" to ROOT_RELS)
        entries.add("ppt/presentation.xml" to presentationXml(totalSlides))
        entries.add("ppt/_rels/presentation.xml.rels" to presentationRels(totalSlides))
        entries.add("ppt/presProps.xml" to PRES_PROPS)
        entries.add("ppt/viewProps.xml" to VIEW_PROPS)
        entries.add("ppt/tableStyles.xml" to TABLE_STYLES)
        entries.add("ppt/theme/theme1.xml" to THEME)
        entries.add("ppt/slideMasters/slideMaster1.xml" to SLIDE_MASTER)
        entries.add("ppt/slideMasters/_rels/slideMaster1.xml.rels" to SLIDE_MASTER_RELS)
        entries.add("ppt/slideLayouts/slideLayout1.xml" to SLIDE_LAYOUT)
        entries.add("ppt/slideLayouts/_rels/slideLayout1.xml.rels" to SLIDE_LAYOUT_RELS)
        finalSlides.forEachIndexed { idx, xml ->
            val n = idx + 1
            entries.add("ppt/slides/slide$n.xml" to xml)
            entries.add("ppt/slides/_rels/slide$n.xml.rels" to SLIDE_RELS)
        }
        writeZip(out, entries)
    }

    private fun titleSlide(data: OutboundExportData): String {
        val content = StringBuilder()
        content.append(
            textBox(
                id = 2, x = MARGIN, y = 1524000L, cx = CONTENT_W, cy = 1005840L,
                paragraphs = para(run("REKAP KIRIM EDP", 3600, true, "0F172A"), "l")
            )
        )
        content.append(
            textBox(
                id = 3, x = MARGIN, y = 2560320L, cx = CONTENT_W, cy = 731520L,
                paragraphs = para(run(data.judul, 2200, true, "1D4ED8"), "l")
            )
        )
        content.append(
            textBox(
                id = 4, x = MARGIN, y = 3383280L, cx = CONTENT_W, cy = 1371600L,
                paragraphs = para(run("Dibuat: ${Formats.dateTime(data.tanggal)}", 1200, false, "64748B"), "l") +
                    para(run("${data.uniqueSku} SKU unik · ${data.totalQty} pcs total · ${data.logs.size} transaksi", 1200, false, "64748B"), "l") +
                    para(run("Pendataan Kirim EDP — SOA Scanner", 1100, false, "94A3B8"), "l")
            )
        )
        content.append(
            textBox(
                id = 5, x = MARGIN, y = SLIDE_H - 548640L, cx = CONTENT_W, cy = 274320L,
                paragraphs = para(run("@@PAGE@@", 900, false, "94A3B8"), "r")
            )
        )
        return slideXml(content.toString())
    }

    private fun tableSlide(data: OutboundExportData, chunk: List<com.agentsdeck.soascanner.data.OutboundPivotRow>, pageIndex: Int, tablePages: Int): String {
        val content = StringBuilder()
        val suffix = if (tablePages > 1) " ($pageIndex/$tablePages)" else ""
        content.append(
            textBox(
                id = 2, x = MARGIN, y = 228600L, cx = CONTENT_W, cy = 502920L,
                paragraphs = para(run("Rekap per SKU$suffix", 2200, true, "0F172A"), "l") +
                    para(run(data.judul, 1100, false, "64748B"), "l")
            )
        )
        val rows = mutableListOf<List<String>>()
        rows.add(HEADER)
        chunk.forEachIndexed { i, r ->
            val no = ((pageIndex - 1) * ROWS_PER_SLIDE + i + 1).toString()
            rows.add(
                listOf(
                    no, r.skuId, clip(r.namaProduk, 90), r.totalQty.toString(), r.jumlahTransaksi.toString()
                )
            )
        }
        content.append(tableFrame(frameId = 3, top = 914400L, rows = rows))
        content.append(
            textBox(
                id = 4, x = MARGIN, y = SLIDE_H - 502920L, cx = CONTENT_W, cy = 274320L,
                paragraphs = para(run("@@PAGE@@", 900, false, "94A3B8"), "r")
            )
        )
        return slideXml(content.toString())
    }

    private fun tableFrame(frameId: Int, top: Long, rows: List<List<String>>): String {
        val headerH = 292608L
        val rowH = 274320L
        val totalH = headerH + (rows.size - 1) * rowH
        val sb = StringBuilder()
        sb.append("<p:graphicFrame><p:nvGraphicFramePr>")
        sb.append("""<p:cNvPr id="$frameId" name="Tabel Rekap"/>""")
        sb.append("""<p:cNvGraphicFramePr><a:graphicFrameLocks noGrp="1"/></p:cNvGraphicFramePr><p:nvPr/></p:nvGraphicFramePr>""")
        sb.append("""<p:xfrm><a:off x="$MARGIN" y="$top"/><a:ext cx="$CONTENT_W" cy="$totalH"/></p:xfrm>""")
        sb.append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/table"><a:tbl>""")
        sb.append("""<a:tblPr firstRow="1" bandRow="0"/>""")
        sb.append("<a:tblGrid>")
        WIDTHS.forEach { sb.append("""<a:gridCol w="$it"/>""") }
        sb.append("</a:tblGrid>")
        rows.forEachIndexed { rIdx, row ->
            val header = rIdx == 0
            val fill = when {
                header -> "1D4ED8"
                rIdx % 2 == 0 -> "F1F5F9"
                else -> "FFFFFF"
            }
            sb.append("""<a:tr h="${if (header) headerH else rowH}">""")
            row.forEachIndexed { cIdx, value ->
                val text = clip(value, MAX_CHARS[cIdx])
                sb.append(tc(text, header, fill, ALIGNS[cIdx]))
            }
            sb.append("</a:tr>")
        }
        sb.append("</a:tbl></a:graphicData></a:graphic></p:graphicFrame>")
        return sb.toString()
    }

    private fun tc(text: String, header: Boolean, fill: String, align: String): String {
        val color = if (header) "FFFFFF" else "0F172A"
        val sz = if (header) 1000 else 950
        val rPr = "<a:rPr lang=\"id-ID\" sz=\"$sz\"" + (if (header) " b=\"1\"" else "") +
            " dirty=\"0\"><a:solidFill><a:srgbClr val=\"$color\"/></a:solidFill></a:rPr>"
        val border = "<a:solidFill><a:srgbClr val=\"CBD5E1\"/></a:solidFill>"
        val tcPr = "<a:tcPr marL=\"45720\" marR=\"45720\" marT=\"18288\" marB=\"18288\" anchor=\"ctr\">" +
            "<a:lnL w=\"6350\">$border</a:lnL><a:lnR w=\"6350\">$border</a:lnR>" +
            "<a:lnT w=\"6350\">$border</a:lnT><a:lnB w=\"6350\">$border</a:lnB>" +
            "<a:solidFill><a:srgbClr val=\"$fill\"/></a:solidFill></a:tcPr>"
        return "<a:tc><a:txBody><a:bodyPr/><a:lstStyle/><a:p><a:pPr algn=\"$align\"/>" +
            "<a:r>$rPr<a:t>${Xml.esc(text)}</a:t></a:r></a:p></a:txBody>$tcPr</a:tc>"
    }

    private fun run(text: String, sz: Int, bold: Boolean, color: String): String {
        val b = if (bold) " b=\"1\"" else ""
        return "<a:r><a:rPr lang=\"id-ID\" sz=\"$sz\"$b dirty=\"0\"><a:solidFill><a:srgbClr val=\"$color\"/></a:solidFill></a:rPr><a:t>${Xml.esc(text)}</a:t></a:r>"
    }

    private fun para(runs: String, align: String): String = "<a:p><a:pPr algn=\"$align\"/>$runs</a:p>"

    private fun textBox(id: Int, x: Long, y: Long, cx: Long, cy: Long, paragraphs: String): String =
        "<p:sp><p:nvSpPr><p:cNvPr id=\"$id\" name=\"Text $id\"/><p:cNvSpPr txBox=\"1\"/><p:nvPr/></p:nvSpPr>" +
            "<p:spPr><a:xfrm><a:off x=\"$x\" y=\"$y\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom><a:noFill/></p:spPr>" +
            "<p:txBody><a:bodyPr wrap=\"square\" lIns=\"0\" tIns=\"0\" rIns=\"0\" bIns=\"0\"/><a:lstStyle/>$paragraphs</p:txBody></p:sp>"

    private fun slideXml(content: String): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
            "<p:sld xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\"><p:cSld><p:spTree>$EMPTY_TREE$content</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>"

    private fun presentationXml(n: Int): String {
        val ids = StringBuilder()
        for (i in 1..n) ids.append("<p:sldId id=\"${255 + i}\" r:id=\"rId${1 + i}\"/>")
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
            "<p:presentation xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" xmlns:p=\"http://schemas.openxmlformats.org/presentationml/2006/main\">" +
            "<p:sldMasterIdLst><p:sldMasterId id=\"2147483648\" r:id=\"rId1\"/></p:sldMasterIdLst><p:sldIdLst>$ids</p:sldIdLst>" +
            "<p:sldSz cx=\"$SLIDE_W\" cy=\"$SLIDE_H\"/><p:notesSz cx=\"6858000\" cy=\"9144000\"/></p:presentation>"
    }

    private fun presentationRels(n: Int): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sb.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        sb.append("<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster\" Target=\"slideMasters/slideMaster1.xml\"/>")
        for (i in 1..n) {
            sb.append("<Relationship Id=\"rId${1 + i}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide\" Target=\"slides/slide$i.xml\"/>")
        }
        sb.append("<Relationship Id=\"rId${2 + n}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme\" Target=\"theme/theme1.xml\"/>")
        sb.append("<Relationship Id=\"rId${3 + n}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/presProps\" Target=\"presProps.xml\"/>")
        sb.append("<Relationship Id=\"rId${4 + n}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/viewProps\" Target=\"viewProps.xml\"/>")
        sb.append("<Relationship Id=\"rId${5 + n}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/tableStyles\" Target=\"tableStyles.xml\"/>")
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun contentTypes(n: Int): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
        sb.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        sb.append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        sb.append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        sb.append("<Override PartName=\"/ppt/presentation.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml\"/>")
        sb.append("<Override PartName=\"/ppt/slideMasters/slideMaster1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml\"/>")
        sb.append("<Override PartName=\"/ppt/slideLayouts/slideLayout1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml\"/>")
        sb.append("<Override PartName=\"/ppt/theme/theme1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.theme+xml\"/>")
        sb.append("<Override PartName=\"/ppt/presProps.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.presProps+xml\"/>")
        sb.append("<Override PartName=\"/ppt/viewProps.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.viewProps+xml\"/>")
        sb.append("<Override PartName=\"/ppt/tableStyles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.tableStyles+xml\"/>")
        for (i in 1..n) {
            sb.append("<Override PartName=\"/ppt/slides/slide$i.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slide+xml\"/>")
        }
        sb.append("</Types>")
        return sb.toString()
    }

    private const val EMPTY_TREE =
        "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>" +
            "<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/><a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>"

    private const val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""

    private const val PRES_PROPS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentationPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"/>"""

    private const val VIEW_PROPS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:viewPr xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:normalViewPr><p:restoredLeft sz="15620"/><p:restoredTop sz="94660"/></p:normalViewPr><p:slideViewPr><p:cSldViewPr><p:cViewPr varScale="1"><p:scale><a:sx n="100" d="100"/><a:sy n="100" d="100"/></p:scale><p:origin x="0" y="0"/></p:cViewPr><p:guideLst/></p:cSldViewPr></p:slideViewPr><p:notesTextViewPr><p:cViewPr><p:scale><a:sx n="100" d="100"/><a:sy n="100" d="100"/></p:scale><p:origin x="0" y="0"/></p:cViewPr></p:notesTextViewPr><p:gridSpacing cx="72008" cy="72008"/></p:viewPr>"""

    private const val TABLE_STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:tblStyleLst xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" def="{5C22544A-7EE6-4342-B048-85BDC9FD1C3A}"/>"""

    private const val SLIDE_MASTER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree>$EMPTY_TREE</p:spTree></p:cSld><p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/><p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst></p:sldMaster>"""

    private const val SLIDE_MASTER_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

    private const val SLIDE_LAYOUT = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1"><p:cSld name="Blank"><p:spTree>$EMPTY_TREE</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>"""

    private const val SLIDE_LAYOUT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""

    private const val SLIDE_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
</Relationships>"""

    private const val THEME = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Office Theme"><a:themeElements><a:clrScheme name="Office"><a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1><a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1><a:dk2><a:srgbClr val="44546A"/></a:dk2><a:lt2><a:srgbClr val="E7E6E6"/></a:lt2><a:accent1><a:srgbClr val="1D4ED8"/></a:accent1><a:accent2><a:srgbClr val="ED7D31"/></a:accent2><a:accent3><a:srgbClr val="A5A5A5"/></a:accent3><a:accent4><a:srgbClr val="FFC000"/></a:accent4><a:accent5><a:srgbClr val="5B9BD5"/></a:accent5><a:accent6><a:srgbClr val="70AD47"/></a:accent6><a:hlink><a:srgbClr val="0563C1"/></a:hlink><a:folHlink><a:srgbClr val="954F72"/></a:folHlink></a:clrScheme><a:fontScheme name="Office"><a:majorFont><a:latin typeface="Calibri Light"/><a:ea typeface=""/><a:cs typeface=""/></a:majorFont><a:minorFont><a:latin typeface="Calibri"/><a:ea typeface=""/><a:cs typeface=""/></a:minorFont></a:fontScheme><a:fmtScheme name="Office"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"><a:tint val="50000"/></a:schemeClr></a:solidFill><a:solidFill><a:schemeClr val="phClr"><a:shade val="50000"/></a:schemeClr></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="6350" cap="flat" cmpd="sng" algn="ctr"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:prstDash val="solid"/></a:ln><a:ln w="12700" cap="flat" cmpd="sng" algn="ctr"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:prstDash val="solid"/></a:ln><a:ln w="19050" cap="flat" cmpd="sng" algn="ctr"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:prstDash val="solid"/></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill><a:solidFill><a:schemeClr val="phClr"><a:tint val="95000"/></a:schemeClr></a:solidFill><a:solidFill><a:schemeClr val="phClr"><a:shade val="90000"/></a:schemeClr></a:solidFill></a:bgFillStyleLst></a:fmtScheme></a:themeElements><a:objectDefaults/><a:extraClrSchemeLst/></a:theme>"""
}
