package com.agentsdeck.soascanner.importer

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.StringReader
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parser file EDP tanpa dependency eksternal:
 * - .xlsx : baca ZIP (sharedStrings + sheet pertama) lewat DOM.
 * - .csv  : parser CSV ringan (mendukung kutip, delimiter , ; tab).
 * - .docx : baca tabel pertama di word/document.xml.
 */
object EdpParser {

    fun parse(fileName: String, input: InputStream): List<List<String>> {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val bytes = input.use { it.readBytes() }
        return when (ext) {
            "xlsx" -> parseXlsx(bytes)
            "csv" -> parseCsv(decodeText(bytes))
            "docx" -> parseDocx(bytes)
            else -> throw EdpParseException("Format file tidak didukung. Gunakan .xlsx, .csv, atau .docx.")
        }
    }

    fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: Exception) {
            String(bytes, Charsets.ISO_8859_1)
        }
    }

    fun parseCsv(text: String, delimiter: Char? = null): List<List<String>> {
        val input = text.replace("\u0000", "").removePrefix("\uFEFF")
        val delim = delimiter ?: detectDelimiter(input)
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        var atLineStart = true
        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> {
                        if (field.isEmpty()) inQuotes = true else field.append('"')
                    }
                    delim -> {
                        row.add(field.toString())
                        field.setLength(0)
                        atLineStart = false
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = ArrayList()
                        atLineStart = true
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        rows.add(row)
                        row = ArrayList()
                        atLineStart = true
                    }
                    else -> {
                        field.append(ch)
                        atLineStart = false
                    }
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty() || !atLineStart) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }

    private fun detectDelimiter(text: String): Char {
        val delims = charArrayOf(',', ';', '\t')
        val counts = IntArray(3)
        var inQuotes = false
        var lines = 0
        for (ch in text) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == '\n' -> {
                    lines++
                    if (lines >= 12) break
                }
                !inQuotes -> {
                    for (k in 0..2) if (ch == delims[k]) counts[k]++
                }
            }
        }
        val best = counts.maxOrNull() ?: 0
        if (best == 0) return ','
        return delims[counts.indexOf(best)]
    }

    // ------------------------------------------------------------ XLSX
    fun parseXlsx(bytes: ByteArray): List<List<String>> {
        val entries = readZipEntries(bytes) { name ->
            val n = name.lowercase()
            n == "xl/workbook.xml" ||
                n == "xl/_rels/workbook.xml.rels" ||
                n == "xl/sharedstrings.xml" ||
                (n.startsWith("xl/worksheets/") && n.endsWith(".xml") && !n.contains("/_rels/"))
        }
        if (entries.isEmpty()) throw EdpParseException("File bukan Excel (.xlsx) yang valid.")

        val sharedStrings = ArrayList<String>()
        findEntry(entries, "xl/sharedStrings.xml")?.let { data ->
            val doc = parseXml(data)
            for (si in doc.documentElement.descendants("si")) {
                sharedStrings.add(si.descendants("t").joinToString("") { it.textContent ?: "" })
            }
        }

        val sheetBytes = findFirstSheetBytes(entries)
        val sheetDoc = parseXml(sheetBytes)
        val sheetData = sheetDoc.documentElement.descendants("sheetData").firstOrNull() ?: return emptyList()

        val rows = ArrayList<List<String>>()
        for (rowEl in sheetData.childElements()) {
            if (rowEl.local() != "row") continue
            val values = HashMap<Int, String>()
            var lastCol = -1
            for (cell in rowEl.childElements()) {
                if (cell.local() != "c") continue
                val ref = cell.getAttribute("r")
                val col = if (ref.isNotEmpty()) columnIndexOfRef(ref) else lastCol + 1
                if (col < 0) continue
                lastCol = col
                val type = cell.getAttribute("t")
                val raw = when (type) {
                    "s" -> {
                        val idx = cell.descendants("v").firstOrNull()?.textContent?.trim()?.toIntOrNull()
                        idx?.let { sharedStrings.getOrNull(it) } ?: ""
                    }
                    "inlineStr" -> cell.descendants("t").joinToString("") { it.textContent ?: "" }
                    "b" -> if (cell.descendants("v").firstOrNull()?.textContent?.trim() == "1") "TRUE" else "FALSE"
                    else -> cell.descendants("v").firstOrNull()?.textContent ?: ""
                }
                values[col] = raw
            }
            if (values.isEmpty()) {
                rows.add(emptyList())
            } else {
                val max = values.keys.maxOrNull() ?: 0
                val row = MutableList(max + 1) { "" }
                values.forEach { (c, v) -> if (c in row.indices) row[c] = v }
                rows.add(row)
            }
        }
        return rows
    }

    private fun findFirstSheetBytes(entries: Map<String, ByteArray>): ByteArray {
        var sheetPath: String? = null
        val wbBytes = findEntry(entries, "xl/workbook.xml")
        if (wbBytes != null) {
            val wbDoc = parseXml(wbBytes)
            val firstSheet = wbDoc.documentElement.descendants("sheet").firstOrNull()
            val rid = firstSheet?.let { attrByLocalName(it, "id") }
            val relsBytes = findEntry(entries, "xl/_rels/workbook.xml.rels")
            if (rid != null && relsBytes != null) {
                val relsDoc = parseXml(relsBytes)
                val rel = relsDoc.documentElement.descendants("Relationship")
                    .firstOrNull { it.getAttribute("Id") == rid || attrByLocalName(it, "id") == rid }
                val target = rel?.getAttribute("Target")?.trim().orEmpty()
                if (target.isNotEmpty()) {
                    sheetPath = when {
                        target.startsWith("/") -> target.trimStart('/')
                        target.startsWith("xl/", ignoreCase = true) -> target
                        else -> "xl/" + target
                    }
                }
            }
        }
        val byPath = sheetPath?.let { p -> entries.entries.firstOrNull { it.key.equals(p, ignoreCase = true) }?.value }
        if (byPath != null) return byPath
        return entries.entries
            .filter { it.key.lowercase().startsWith("xl/worksheets/") && it.key.lowercase().endsWith(".xml") }
            .minByOrNull { it.key }?.value
            ?: throw EdpParseException("Worksheet Excel tidak ditemukan.")
    }

    private fun columnIndexOfRef(ref: String): Int {
        var col = 0
        var seenLetter = false
        for (ch in ref) {
            if (ch.isLetter()) {
                seenLetter = true
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else if (seenLetter) {
                break
            }
        }
        return if (seenLetter) col - 1 else -1
    }

    // ------------------------------------------------------------ DOCX
    fun parseDocx(bytes: ByteArray): List<List<String>> {
        val entries = readZipEntries(bytes) { it.equals("word/document.xml", ignoreCase = true) }
        val docBytes = entries.values.firstOrNull() ?: throw EdpParseException("File bukan Word (.docx) yang valid.")
        val doc = parseXml(docBytes)
        val table = doc.documentElement.descendants("tbl").firstOrNull()
            ?: throw EdpParseException("Tabel tidak ditemukan di dokumen Word.")
        val rows = ArrayList<List<String>>()
        for (tr in table.childElements()) {
            if (tr.local() != "tr") continue
            val cells = ArrayList<String>()
            for (tc in tr.childElements()) {
                if (tc.local() != "tc") continue
                val paragraphs = ArrayList<String>()
                for (p in tc.descendants("p")) {
                    val text = p.descendants("t").joinToString("") { it.textContent ?: "" }
                    paragraphs.add(text)
                }
                cells.add(paragraphs.joinToString(" ").trim())
            }
            rows.add(cells)
        }
        if (rows.isEmpty()) throw EdpParseException("Tabel di dokumen Word kosong.")
        return rows
    }

    // ------------------------------------------------------------ helpers
    private fun readZipEntries(bytes: ByteArray, wanted: (String) -> Boolean): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory && wanted(entry.name)) {
                        result[entry.name] = zis.readBytes()
                    }
                    zis.closeEntry()
                }
            }
        } catch (_: Exception) {
            throw EdpParseException("File tidak bisa dibaca. Pastikan file tidak rusak.")
        }
        return result
    }

    private fun findEntry(entries: Map<String, ByteArray>, path: String): ByteArray? =
        entries.entries.firstOrNull { it.key.equals(path, ignoreCase = true) }?.value

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
            try { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) } catch (_: Throwable) {}
            try { setFeature("http://xml.org/sax/features/external-general-entities", false) } catch (_: Throwable) {}
            try { setFeature("http://xml.org/sax/features/external-parameter-entities", false) } catch (_: Throwable) {}
        }
        val builder = factory.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> org.xml.sax.InputSource(StringReader("")) }
        return try {
            builder.parse(ByteArrayInputStream(bytes))
        } catch (_: Exception) {
            throw EdpParseException("Isi dokumen tidak bisa dibaca (XML rusak).")
        }
    }

    private fun Element.local(): String = localName ?: tagName.substringAfter(':')

    private fun Element.childElements(): List<Element> {
        val out = ArrayList<Element>()
        var n: Node? = firstChild
        while (n != null) {
            if (n is Element) out.add(n)
            n = n.nextSibling
        }
        return out
    }

    private fun Element.descendants(local: String): Sequence<Element> = sequence {
        for (child in childElements()) {
            if (child.local() == local) yield(child)
            yieldAll(child.descendants(local))
        }
    }

    private fun attrByLocalName(el: Element, local: String): String? {
        val attrs = el.attributes
        for (i in 0 until attrs.length) {
            val a = attrs.item(i)
            val name = a.localName ?: a.nodeName.substringAfter(':')
            if (name == local) return a.nodeValue
        }
        return null
    }
}
