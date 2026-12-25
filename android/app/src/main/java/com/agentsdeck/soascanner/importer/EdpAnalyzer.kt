package com.agentsdeck.soascanner.importer

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object EdpAnalyzer {

    private val NO_KEYS = listOf("no", "urut", "baris", "number", "nomor")
    private val ID_KEYS = listOf("id", "kode", "sku", "barcode", "itemid", "kodebarang", "plu", "idbarang", "partnumber")
    private val NAMA_KEYS = listOf("nama", "namaproduk", "namabarang", "deskripsi", "item", "produk", "description")
    private val QTY_KEYS = listOf("qty", "jumlah", "jml", "target", "total", "pcs", "quantity")

    fun normalizeHeader(raw: String): String =
        raw.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")

    fun columnLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = n / 26 - 1
        }
        return sb.toString()
    }

    fun columnLabel(headers: List<String>, index: Int): String {
        val header = headers.getOrNull(index)?.trim().orEmpty()
        val letter = columnLetter(index)
        return if (header.isEmpty() || header == "Kolom $letter") "Kolom $letter" else "$letter · $header"
    }

    /** Rumuskan baris header lalu pisahkan data. Header harus memuat ID, Nama, dan QTY. */
    fun buildSheet(grid: List<List<String>>): EdpSheet {
        val nonEmpty = grid.filter { row -> row.any { it.isNotBlank() } }
        val emptyCount = grid.size - nonEmpty.size
        if (nonEmpty.isEmpty()) throw EdpParseException("File kosong — tidak ada data yang bisa dibaca.")
        val cols = nonEmpty.maxOf { row -> row.indexOfLast { it.isNotBlank() } + 1 }.coerceAtLeast(1)
        val rows = nonEmpty.map { row -> List(cols) { idx -> row.getOrNull(idx) ?: "" } }

        var headerIdx = -1
        var bestScore = -1
        val limit = minOf(12, rows.size)
        for (i in 0 until limit) {
            val headers = rows[i].map { it.trim() }
            if (headers.count { it.isNotBlank() } < 3) continue
            val m = detect(headers)
            if (m.idCol == null || m.namaCol == null || m.qtyCol == null) continue
            val score = listOfNotNull(m.idCol, m.namaCol, m.qtyCol, m.noUrutCol).size
            if (score > bestScore) {
                bestScore = score
                headerIdx = i
            }
        }

        return if (headerIdx >= 0) {
            EdpSheet(
                headers = rows[headerIdx].map { it.trim() },
                dataRows = rows.drop(headerIdx + 1),
                headerRowIndex = headerIdx,
                headerDetected = true,
                emptyRowsSkipped = emptyCount
            )
        } else {
            EdpSheet(
                headers = List(cols) { "Kolom ${columnLetter(it)}" },
                dataRows = rows,
                headerRowIndex = -1,
                headerDetected = false,
                emptyRowsSkipped = emptyCount
            )
        }
    }

    fun detect(headers: List<String>): EdpMapping {
        data class Cand(val field: Int, val col: Int, val score: Int)
        val fields = listOf(ID_KEYS, NAMA_KEYS, QTY_KEYS, NO_KEYS)
        val candidates = ArrayList<Cand>()
        headers.forEachIndexed { col, raw ->
            val h = normalizeHeader(raw)
            if (h.isEmpty()) return@forEachIndexed
            fields.forEachIndexed { fieldIdx, keys ->
                var best = 0
                keys.forEachIndexed { keyIdx, key ->
                    val score = when {
                        h == key -> 100 - keyIdx
                        key.length >= 3 && h.startsWith(key) -> 60 - keyIdx
                        else -> 0
                    }
                    if (score > best) best = score
                }
                if (best > 0) candidates.add(Cand(fieldIdx, col, best))
            }
        }
        candidates.sortWith(compareByDescending<Cand> { it.score }.thenBy { it.field }.thenBy { it.col })
        val assigned = arrayOfNulls<Int>(4)
        val used = HashSet<Int>()
        for (c in candidates) {
            if (assigned[c.field] == null && c.col !in used) {
                assigned[c.field] = c.col
                used.add(c.col)
            }
        }
        return EdpMapping(
            noUrutCol = assigned[3],
            idCol = assigned[0],
            namaCol = assigned[1],
            qtyCol = assigned[2],
            detected = true
        )
    }

    fun mappingError(mapping: EdpMapping): String? {
        val missing = ArrayList<String>()
        if (mapping.idCol == null) missing.add("ID")
        if (mapping.namaCol == null) missing.add("Nama Produk")
        if (mapping.qtyCol == null) missing.add("QTY")
        return if (missing.isEmpty()) null else "Pilih kolom untuk ${missing.joinToString(", ")}."
    }

    fun preview(sheet: EdpSheet, mapping: EdpMapping, limit: Int = 5): List<PreviewRow> {
        return sheet.dataRows.filter { row -> row.any { it.isNotBlank() } }.take(limit).mapIndexed { idx, row ->
            val no = mapping.noUrutCol?.let { col -> row.getOrNull(col)?.trim() }?.takeIf { it.orEmpty().isNotEmpty() }
                ?: (idx + 1).toString()
            val sku = mapping.idCol?.let { normalizeSku(row.getOrNull(it).orEmpty()) }.orEmpty()
            val nama = mapping.namaCol?.let { row.getOrNull(it)?.trim().orEmpty() }.orEmpty()
            val qtyRaw = mapping.qtyCol?.let { row.getOrNull(it).orEmpty() }.orEmpty().trim()
            val qty = parseQty(qtyRaw)?.toString() ?: qtyRaw
            PreviewRow(no, sku.ifEmpty { "—" }, nama.ifEmpty { "—" }, qty.ifEmpty { "—" })
        }
    }

    fun buildItems(sheet: EdpSheet, mapping: EdpMapping): ImportBuildResult {
        val idCol = mapping.idCol ?: throw EdpParseException("Kolom ID belum dipilih.")
        val namaCol = mapping.namaCol ?: throw EdpParseException("Kolom Nama Produk belum dipilih.")
        val qtyCol = mapping.qtyCol ?: throw EdpParseException("Kolom QTY belum dipilih.")
        val items = ArrayList<ImportedItem>()
        var skipped = 0
        var generatedNo = 0
        for (row in sheet.dataRows) {
            if (row.none { it.isNotBlank() }) {
                skipped++
                continue
            }
            val sku = normalizeSku(row.getOrNull(idCol).orEmpty())
            val qty = parseQty(row.getOrNull(qtyCol).orEmpty())
            if (sku.isEmpty() || isFooterSku(sku) || qty == null || qty <= 0) {
                skipped++
                continue
            }
            val rawName = row.getOrNull(namaCol).orEmpty().replace("\u00A0", " ").trim().replace(Regex("\\s+"), " ")
            val name = rawName.ifEmpty { "(tanpa nama)" }
            val mappedNo = mapping.noUrutCol?.let { parseQty(row.getOrNull(it).orEmpty()) }?.takeIf { it > 0 }
            generatedNo++
            items.add(ImportedItem(mappedNo ?: generatedNo, sku, name, qty))
        }
        return ImportBuildResult(items, skipped)
    }

    private fun isFooterSku(sku: String): Boolean {
        val n = normalizeHeader(sku)
        return n == "total" || n == "grandtotal" || n == "subtotal" || n == "jumlah" || n == "totalqty" || n == "totalitem"
    }

    /** SKU selalu String; nol di depan dipertahankan, akhiran ".0" dari sel numerik dibuang. */
    fun normalizeSku(raw: String): String {
        var s = raw.replace("\u00A0", " ").trim()
        if (s.startsWith("'")) s = s.substring(1).trim()
        if (s.matches(Regex("-?\\d+\\.0+"))) s = s.substringBefore('.')
        if (s.matches(Regex("^-?\\d+(\\.\\d+)?[eE][+-]?\\d+$"))) {
            try {
                s = BigDecimal(s).stripTrailingZeros().toPlainString()
            } catch (_: Exception) {
            }
        }
        return s
    }

    fun parseQty(raw: String): Int? {
        var s = raw.replace("\u00A0", " ").trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return null
        s = s.replace(" ", "")
        val match = Regex("-?\\d[\\d.,]*").find(s) ?: return null
        var num = match.value.trimEnd('.', ',')
        if (num.isEmpty() || num == "-") return null
        if (num.matches(Regex("-?\\d{1,3}(\\.\\d{3})+"))) num = num.replace(".", "")
        num = num.replace(',', '.')
        val parsed = try {
            BigDecimal(num)
        } catch (_: Exception) {
            return null
        }
        // Data EDP tidak mungkin minus: sel bernilai "-1" (dari formula/format Excel) dibaca sebagai 1.
        val bd = parsed.abs()
        if (bd <= BigDecimal.ZERO) return null
        return try {
            bd.setScale(0, RoundingMode.HALF_UP).intValueExact().takeIf { it > 0 }
        } catch (_: Exception) {
            null
        }
    }
}
